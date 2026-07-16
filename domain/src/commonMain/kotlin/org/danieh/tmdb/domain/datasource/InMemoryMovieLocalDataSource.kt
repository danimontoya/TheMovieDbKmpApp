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

    override suspend fun insertMovies(movies: List<Movie>) {
        _movies.value += movies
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
                if (index != -1) this[index] = this[index].copy(isWatchLater = isWatchLater)
            }
        }

    override fun getWatchLaterMovies(): Flow<List<Movie>> =
        _movies.asStateFlow().map { list -> list.filter { it.isWatchLater } }

    override suspend fun setWatchLaterNote(id: Int, note: String) =
        _movies.update {
            it.toMutableList().apply {
                val index = indexOfFirst { movie -> movie.id == id }
                if (index != -1) this[index] = this[index].copy(watchLaterNote = note)
            }
        }

    override suspend fun removeWatchLater(ids: List<Int>) {
        val idSet = ids.toSet()
        _movies.update { list -> list.map { if (it.id in idSet) it.copy(isWatchLater = false) else it } }
    }

    override suspend fun clearWatchLaterNotes(ids: List<Int>) {
        val idSet = ids.toSet()
        _movies.update { list -> list.map { if (it.id in idSet) it.copy(watchLaterNote = "") else it } }
    }

    suspend fun cleanUpMovies() = _movies.update { emptyList() }
}
