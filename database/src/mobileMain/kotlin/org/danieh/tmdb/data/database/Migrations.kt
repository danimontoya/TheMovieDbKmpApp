package org.danieh.tmdb.data.database

import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

val MIGRATION_5_6 = object : Migration(5, 6) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `watch_later` (
                `movieId` INTEGER NOT NULL,
                PRIMARY KEY(`movieId`),
                FOREIGN KEY(`movieId`) REFERENCES `movies`(`movieId`)
            )
            """.trimIndent()
        )
    }
}

val MIGRATION_6_7 = object : Migration(6, 7) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("ALTER TABLE watch_later ADD COLUMN note TEXT NOT NULL DEFAULT ''")
    }
}

/** Movies saved before this migration get addedAt = 0 and keep a stable order by id. */
val MIGRATION_7_8 = object : Migration(7, 8) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("ALTER TABLE watch_later ADD COLUMN addedAt INTEGER NOT NULL DEFAULT 0")
    }
}

val MIGRATION_8_9 = object : Migration(8, 9) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("ALTER TABLE movies ADD COLUMN popularRank INTEGER")
    }
}
