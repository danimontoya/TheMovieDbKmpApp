package org.danieh.tmdb.domain

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.danieh.tmdb.domain.model.anyMovie
import org.danieh.tmdb.domain.usecase.observeWatchLaterMoviesUseCase
import org.danieh.tmdb.domain.usecase.toggleWatchLaterUseCase
import org.danieh.tmdb.domain.usecase.updateWatchLaterNoteUseCase
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

class UpdateWatchLaterNoteUseCaseTest {

    private val databaseScopeFake = DatabaseScopeFake()

    @Test
    fun `updating the note is reflected in the watch later list`() = runTest {
        databaseScopeFake.movieLocalDataSource.insertMovies(listOf(anyMovie(id = 1)))
        context(databaseScopeFake) { toggleWatchLaterUseCase(id = 1, isWatchLater = true) }

        context(databaseScopeFake) { updateWatchLaterNoteUseCase(id = 1, note = "recommended by Alex") }

        val watchLaterMovies = context(databaseScopeFake) { observeWatchLaterMoviesUseCase() }.first()
        assertEquals(listOf("recommended by Alex"), watchLaterMovies.map { it.watchLaterNote })
    }

    @AfterTest
    fun after() = runTest { databaseScopeFake.cleanUpMovies() }
}
