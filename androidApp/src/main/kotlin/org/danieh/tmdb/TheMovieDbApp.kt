package org.danieh.tmdb

import android.app.Application
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.Dispatchers
import org.danieh.tmdb.data.database.MIGRATION_5_6
import org.danieh.tmdb.data.database.MIGRATION_6_7
import org.danieh.tmdb.data.database.MIGRATION_7_8
import org.danieh.tmdb.data.database.MIGRATION_8_9
import org.danieh.tmdb.data.database.TheMovieAppDatabase
import org.danieh.tmdb.data.database.datasource.RoomGenreLocalDataSource
import org.danieh.tmdb.data.database.datasource.RoomMovieGenreCrossRefLocalDataSource
import org.danieh.tmdb.data.database.datasource.RoomMovieLocalDataSource
import org.danieh.tmdb.data.database.getDatabaseBuilder
import org.danieh.tmdb.domain.scope.DatabaseScope


class TheMovieDbApp : Application() {

    lateinit var appScope: AppDIScope

    private val database: TheMovieAppDatabase by lazy {
        getDatabaseBuilder(applicationContext)
            .fallbackToDestructiveMigrationOnDowngrade(true)
            .addMigrations(MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9)
            .setDriver(BundledSQLiteDriver())
            .setQueryCoroutineContext(Dispatchers.IO)
            .build()
    }

    override fun onCreate() {
        super.onCreate()
        appScope = AppDIScope.invoke(
            databaseScope = DatabaseScope.invoke(
                movieLocalDataSource = RoomMovieLocalDataSource(database.movieDao(), database.watchLaterDao()),
                movieGenreCrossRefLocalDataSource = RoomMovieGenreCrossRefLocalDataSource(database.movieGenreCrossRefDao()),
                genreLocalDataSource = RoomGenreLocalDataSource(database.genreDao())
            )
        )
    }
}
