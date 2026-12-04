package org.danieh.tmdb.data.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow
import org.danieh.tmdb.data.database.model.MovieWithGenres
import org.danieh.tmdb.data.database.model.WatchLaterEntity

@Dao
interface WatchLaterDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(watchLaterEntity: WatchLaterEntity)

    @Query("DELETE FROM watch_later WHERE movieId = :movieId")
    suspend fun delete(movieId: Int)

    @Query("DELETE FROM watch_later WHERE movieId IN (:movieIds)")
    suspend fun deleteAll(movieIds: List<Int>)

    @Query("UPDATE watch_later SET note = :note WHERE movieId = :movieId")
    suspend fun updateNote(movieId: Int, note: String)

    @Query("UPDATE watch_later SET note = '' WHERE movieId IN (:movieIds)")
    suspend fun clearNotes(movieIds: List<Int>)

    @Transaction
    @Query(
        "SELECT movies.* FROM movies INNER JOIN watch_later ON movies.movieId = watch_later.movieId " +
            "ORDER BY watch_later.addedAt, watch_later.movieId"
    )
    fun getWatchLaterMovies(): Flow<List<MovieWithGenres>>
}
