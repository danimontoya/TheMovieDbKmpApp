package org.danieh.tmdb.domain

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import org.danieh.tmdb.domain.datasource.MovieLocalDataSource
import org.danieh.tmdb.domain.model.Movie

/** Every write fails, like a SQLite error would. */
internal class FailingMovieLocalDataSource : MovieLocalDataSource {
    private fun fail(): Nothing = throw IllegalStateException("disk I/O error")

    override suspend fun insertMovies(movies: List<Movie>) = fail()
    override fun getAllMovies(): Flow<List<Movie>> = flowOf(emptyList())
    override fun getMovieById(id: Int): Flow<Movie?> = flowOf(null)
    override suspend fun updateMovie(id: Int, runtime: Int) = fail()
    override suspend fun setWatchLater(id: Int, isWatchLater: Boolean) = fail()
    override fun getWatchLaterMovies(): Flow<List<Movie>> = flowOf(emptyList())
    override suspend fun setWatchLaterNote(id: Int, note: String) = fail()
    override suspend fun removeWatchLater(ids: List<Int>) = fail()
    override suspend fun clearWatchLaterNotes(ids: List<Int>) = fail()
}
