package org.danieh.tmdb.data.database.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey

@Entity(
    tableName = "watch_later",
    foreignKeys = [
        ForeignKey(
            entity = MovieEntity::class,
            parentColumns = ["movieId"],
            childColumns = ["movieId"]
        )
    ]
)
data class WatchLaterEntity(
    @PrimaryKey val movieId: Int,
    val note: String = "",
    /** Epoch millis when the movie was added; orders the watch later list. */
    val addedAt: Long = 0L
)
