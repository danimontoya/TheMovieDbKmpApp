package org.danieh.tmdb.domain.datasource

import org.danieh.tmdb.domain.model.Movie
import kotlinx.coroutines.flow.Flow

interface MovieLocalDataSource {
    /**
     * Upserts [movies] by id, giving each one `popularRank = startRank + index`. Watch-later state
     * and notes are kept. With [resetRanking], every stored movie loses its rank first, so only
     * these movies remain in the popular list.
     */
    suspend fun insertPopularMovies(movies: List<Movie>, startRank: Int, resetRanking: Boolean)

    /** Removes the popular rank of every movie ranked at [rank] or below (higher numbers). */
    suspend fun clearPopularRanksFrom(rank: Int)

    /** Movies with a popular rank, in rank order. */
    fun getPopularMovies(): Flow<List<Movie>>

    fun getMovieById(id: Int): Flow<Movie?>

    suspend fun updateMovie(id: Int, runtime: Int)

    suspend fun setWatchLater(id: Int, isWatchLater: Boolean)

    fun getWatchLaterMovies(): Flow<List<Movie>>

    suspend fun setWatchLaterNote(id: Int, note: String)

    suspend fun removeWatchLater(ids: List<Int>)

    suspend fun clearWatchLaterNotes(ids: List<Int>)
}
