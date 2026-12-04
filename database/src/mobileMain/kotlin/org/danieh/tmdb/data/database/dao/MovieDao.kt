package org.danieh.tmdb.data.database.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import org.danieh.tmdb.data.database.model.MovieEntity
import org.danieh.tmdb.data.database.model.MovieWithGenres
import kotlinx.coroutines.flow.Flow

@Dao
interface MovieDao {
    /** Insert-or-update by id: unlike REPLACE, it never deletes the row `watch_later` points to. */
    @Upsert
    suspend fun upsertMovies(movies: List<MovieEntity>)

    @Query("UPDATE movies SET popularRank = NULL")
    suspend fun clearPopularRanks()

    @Query("UPDATE movies SET popularRank = NULL WHERE popularRank >= :rank")
    suspend fun clearPopularRanksFrom(rank: Int)

    @Transaction
    suspend fun insertPopularMovies(movies: List<MovieEntity>, resetRanking: Boolean) {
        if (resetRanking) clearPopularRanks()
        upsertMovies(movies)
    }

    @Transaction
    @Query("SELECT * FROM movies WHERE popularRank IS NOT NULL ORDER BY popularRank ASC")
    fun getPopularMovies(): Flow<List<MovieWithGenres>>

    @Query("UPDATE movies SET runtime = :runtime WHERE movieId = :id")
    suspend fun updateMovie(id: Int, runtime: Int)

    @Transaction
    @Query("SELECT * FROM movies WHERE movieId = :movieId")
    fun getMovieWithGenres(movieId: Int): Flow<MovieWithGenres?>
}
