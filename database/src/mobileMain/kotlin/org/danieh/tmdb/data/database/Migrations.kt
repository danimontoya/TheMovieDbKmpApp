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
