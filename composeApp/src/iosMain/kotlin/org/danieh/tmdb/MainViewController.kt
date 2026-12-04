package org.danieh.tmdb

import androidx.compose.ui.window.ComposeUIViewController
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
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

fun MainViewController() = ComposeUIViewController {
    val database: TheMovieAppDatabase =
        getDatabaseBuilder()
            .fallbackToDestructiveMigrationOnDowngrade(true)
            .addMigrations(MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9)
            .setDriver(BundledSQLiteDriver())
            .setQueryCoroutineContext(Dispatchers.IO)
            .build()

    with(
        AppDIScope.invoke(
            databaseScope = DatabaseScope.invoke(
                movieLocalDataSource = RoomMovieLocalDataSource(database.movieDao(), database.watchLaterDao()),
                movieGenreCrossRefLocalDataSource = RoomMovieGenreCrossRefLocalDataSource(database.movieGenreCrossRefDao()),
                genreLocalDataSource = RoomGenreLocalDataSource(database.genreDao())
            )
        )
    ) {
        TheMovieApp(
            popularMoviesViewModelFactory,
            movieDetailsViewModelFactory,
            watchLaterViewModelFactory
        )
    }
}
