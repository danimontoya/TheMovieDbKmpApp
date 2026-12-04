package org.danieh.tmdb.domain.datasource

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import org.danieh.tmdb.domain.model.Genre
import org.danieh.tmdb.domain.model.Movie

class InMemoryMovieLocalDataSource(
    private val genreLocalDataSource: InMemoryGenreLocalDataSource,
    private val movieGenreCrossRefLocalDataSource: InMemoryMovieGenreCrossRefLocalDataSource
) : MovieLocalDataSource {

    private val _movies: MutableStateFlow<List<Movie>> by lazy { MutableStateFlow(emptyList()) }

    /** Order in which movies were added to watch later, mirroring `watch_later.addedAt` in Room. */
    private val watchLaterAddedAt = mutableMapOf<Int, Long>()
    private var watchLaterSequence = 0L

    /**
     * Upserts by id, like Room's REPLACE on `movies`: a re-sync replaces the movie data but keeps
     * the watch-later state, which in Room lives in its own `watch_later` table.
     */
    override suspend fun insertMovies(movies: List<Movie>) =
        _movies.update { current ->
            val currentById = current.associateBy { it.id }
            val incomingById = movies.associateBy { it.id }.mapValues { (id, movie) ->
                currentById[id]?.let { existing ->
                    movie.copy(isWatchLater = existing.isWatchLater, watchLaterNote = existing.watchLaterNote)
                } ?: movie
            }
            current.map { incomingById[it.id] ?: it } +
                incomingById.values.filter { it.id !in currentById }
        }

    override fun getAllMovies(): Flow<List<Movie>> =
        _movies.asStateFlow()

    override fun getMovieById(id: Int): Flow<Movie?> =
        _movies.asStateFlow()
            .map { list ->
                list.firstOrNull { it.id == id }?.let { movie: Movie ->
                    val genres: List<Genre> =
                        movieGenreCrossRefLocalDataSource.getGenreIdsByMovie(movieId = id)
                            .mapNotNull { genreLocalDataSource.getGenreById(genreId = it) }
                    movie.copy(genres = genres)
                }
            }

    override suspend fun updateMovie(id: Int, runtime: Int) =
        _movies.update {
            it.toMutableList().apply {
                val index = indexOfFirst { movie -> movie.id == id }
                if (index != -1) this[index] = this[index].copy(runtime = runtime)
            }
        }

    override suspend fun setWatchLater(id: Int, isWatchLater: Boolean) =
        _movies.update {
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
        _movies.asStateFlow().map { list ->
            list.filter { it.isWatchLater }.sortedBy { watchLaterAddedAt[it.id] ?: 0L }
        }

    override suspend fun setWatchLaterNote(id: Int, note: String) =
        _movies.update {
            it.toMutableList().apply {
                val index = indexOfFirst { movie -> movie.id == id }
                if (index != -1) this[index] = this[index].copy(watchLaterNote = note)
            }
        }

    override suspend fun removeWatchLater(ids: List<Int>) {
        val idSet = ids.toSet()
        idSet.forEach { watchLaterAddedAt.remove(it) }
        _movies.update { list ->
            list.map { if (it.id in idSet) it.copy(isWatchLater = false, watchLaterNote = "") else it }
        }
    }

    override suspend fun clearWatchLaterNotes(ids: List<Int>) {
        val idSet = ids.toSet()
        _movies.update { list -> list.map { if (it.id in idSet) it.copy(watchLaterNote = "") else it } }
    }

    suspend fun cleanUpMovies() {
        watchLaterAddedAt.clear()
        _movies.update { emptyList() }
    }
}
