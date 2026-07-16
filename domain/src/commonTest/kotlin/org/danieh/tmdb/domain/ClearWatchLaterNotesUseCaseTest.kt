package org.danieh.tmdb.domain

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.danieh.tmdb.domain.model.anyMovie
import org.danieh.tmdb.domain.usecase.clearWatchLaterNotesUseCase
import org.danieh.tmdb.domain.usecase.observeWatchLaterMoviesUseCase
import org.danieh.tmdb.domain.usecase.toggleWatchLaterUseCase
import org.danieh.tmdb.domain.usecase.updateWatchLaterNoteUseCase
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

class ClearWatchLaterNotesUseCaseTest {

    private val databaseScopeFake = DatabaseScopeFake()

    @Test
    fun `clearing selected ids empties only those movies' notes`() = runTest {
        databaseScopeFake.movieLocalDataSource.insertMovies(listOf(anyMovie(id = 1), anyMovie(id = 2)))
        context(databaseScopeFake) {
            toggleWatchLaterUseCase(id = 1, isWatchLater = true)
            toggleWatchLaterUseCase(id = 2, isWatchLater = true)
            updateWatchLaterNoteUseCase(id = 1, note = "recommended by Alex")
            updateWatchLaterNoteUseCase(id = 2, note = "wait for the sequel")
        }

        context(databaseScopeFake) { clearWatchLaterNotesUseCase(ids = listOf(1)) }

        val watchLaterMovies = context(databaseScopeFake) { observeWatchLaterMoviesUseCase() }.first()
        assertEquals("", watchLaterMovies.first { it.id == 1 }.watchLaterNote)
        assertEquals("wait for the sequel", watchLaterMovies.first { it.id == 2 }.watchLaterNote)
    }

    @AfterTest
    fun after() = runTest { databaseScopeFake.cleanUpMovies() }
}
