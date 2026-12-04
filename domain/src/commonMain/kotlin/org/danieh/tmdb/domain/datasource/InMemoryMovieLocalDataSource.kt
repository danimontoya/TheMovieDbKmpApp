package org.danieh.tmdb.domain.datasource

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import org.danieh.tmdb.domain.model.Genre
import org.danieh.tmdb.domain.model.Movie

class InMemoryMovieLocalDataSource(
    private val genreLocalDataSource: InMemoryGenreLocalDataSource,
    private val movieGenreCrossRefLocalDataSource: InMemoryMovieGenreCrossRefLocalDataSource
) : MovieLocalDataSource {

    /**
     * Movies plus their `popularRank` by id (mirroring the nullable `movies.popularRank` column in
     * Room), kept in one state so the popular list never sees one updated without the other.
     */
    private data class Store(val movies: List<Movie> = emptyList(), val popularRanks: Map<Int, Int> = emptyMap())

    private val store = MutableStateFlow(Store())
    private val movies: Flow<List<Movie>> = store.map { it.movies }

    private fun updateMovies(transform: (List<Movie>) -> List<Movie>) =
        store.update { it.copy(movies = transform(it.movies)) }

    /** Order in which movies were added to watch later, mirroring `watch_later.addedAt` in Room. */
    private val watchLaterAddedAt = mutableMapOf<Int, Long>()
    private var watchLaterSequence = 0L

    /**
     * Upserts by id, like Room's upsert on `movies`: a re-sync replaces the movie data but keeps
     * the watch-later state, which in Room lives in its own `watch_later` table.
     */
    override suspend fun insertPopularMovies(movies: List<Movie>, startRank: Int, resetRanking: Boolean) =
        store.update { (current, ranks) ->
            val currentById = current.associateBy { it.id }
            val incomingById = movies.associateBy { it.id }.mapValues { (id, movie) ->
                currentById[id]?.let { existing ->
                    movie.copy(isWatchLater = existing.isWatchLater, watchLaterNote = existing.watchLaterNote)
                } ?: movie
            }
            Store(
                movies = current.map { incomingById[it.id] ?: it } +
                    incomingById.values.filter { it.id !in currentById },
                popularRanks = (if (resetRanking) emptyMap() else ranks) +
                    movies.mapIndexed { index, movie -> movie.id to startRank + index }
            )
        }

    override suspend fun clearPopularRanksFrom(rank: Int) =
        store.update { it.copy(popularRanks = it.popularRanks.filterValues { value -> value < rank }) }

    override fun getPopularMovies(): Flow<List<Movie>> =
        store.map { (movies, ranks) ->
            movies.filter { it.id in ranks }.sortedBy { ranks.getValue(it.id) }
        }

    override fun getMovieById(id: Int): Flow<Movie?> =
        movies
            .map { list ->
                list.firstOrNull { it.id == id }?.let { movie: Movie ->
                    val genres: List<Genre> =
                        movieGenreCrossRefLocalDataSource.getGenreIdsByMovie(movieId = id)
                            .mapNotNull { genreLocalDataSource.getGenreById(genreId = it) }
                    movie.copy(genres = genres)
                }
            }

    override suspend fun updateMovie(id: Int, runtime: Int) =
        updateMovies {
            it.toMutableList().apply {
                val index = indexOfFirst { movie -> movie.id == id }
                if (index != -1) this[index] = this[index].copy(runtime = runtime)
            }
        }

    override suspend fun setWatchLater(id: Int, isWatchLater: Boolean) =
        updateMovies {
            it.toMutableList().apply {
                val index = indexOfFirst { movie -> movie.id == id }
                if (index == -1) return@apply
                val movie = this[index]
                this[index] = when {
                    // Like Room's insert IGNORE: adding an already saved movie keeps its note and position.
                    isWatchLater && movie.isWatchLater -> movie
                    isWatchLater -> {
                        watchLaterAddedAt[id] = ++watchLaterSequence
                        movie.copy(isWatchLater = true)
                    }
                    // Like deleting the `watch_later` row: the note goes away with it.
                    else -> {
                        watchLaterAddedAt.remove(id)
                        movie.copy(isWatchLater = false, watchLaterNote = "")
                    }
                }
            }
        }

    override fun getWatchLaterMovies(): Flow<List<Movie>> =
        movies.map { list ->
            list.filter { it.isWatchLater }.sortedBy { watchLaterAddedAt[it.id] ?: 0L }
        }

    override suspend fun setWatchLaterNote(id: Int, note: String) =
        updateMovies {
            it.toMutableList().apply {
                val index = indexOfFirst { movie -> movie.id == id }
                if (index != -1) this[index] = this[index].copy(watchLaterNote = note)
            }
        }

    override suspend fun removeWatchLater(ids: List<Int>) {
        val idSet = ids.toSet()
        idSet.forEach { watchLaterAddedAt.remove(it) }
        updateMovies { list ->
            list.map { if (it.id in idSet) it.copy(isWatchLater = false, watchLaterNote = "") else it }
        }
    }

    override suspend fun clearWatchLaterNotes(ids: List<Int>) {
        val idSet = ids.toSet()
        updateMovies { list -> list.map { if (it.id in idSet) it.copy(watchLaterNote = "") else it } }
    }

    suspend fun cleanUpMovies() {
        watchLaterAddedAt.clear()
        store.update { Store() }
    }
}
