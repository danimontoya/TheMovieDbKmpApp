package org.danieh.tmdb.domain.datasource

import org.danieh.tmdb.domain.model.Movie
import kotlinx.coroutines.flow.Flow

interface MovieLocalDataSource {
    suspend fun insertPopularMovies(movies: List<Movie>, startRank: Int, resetRanking: Boolean)

    suspend fun clearPopularRanksFrom(rank: Int)

    fun getPopularMovies(): Flow<List<Movie>>

    fun getMovieById(id: Int): Flow<Movie?>

    suspend fun updateMovie(id: Int, runtime: Int)

    suspend fun setWatchLater(id: Int, isWatchLater: Boolean)

    fun getWatchLaterMovies(): Flow<List<Movie>>

    suspend fun setWatchLaterNote(id: Int, note: String)

    suspend fun removeWatchLater(ids: List<Int>)

    suspend fun clearWatchLaterNotes(ids: List<Int>)
}
