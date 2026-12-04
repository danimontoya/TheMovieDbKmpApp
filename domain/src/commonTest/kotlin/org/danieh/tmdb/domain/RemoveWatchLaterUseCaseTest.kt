package org.danieh.tmdb.domain

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.danieh.tmdb.domain.model.anyMovie
import org.danieh.tmdb.domain.usecase.observeWatchLaterMoviesUseCase
import org.danieh.tmdb.domain.usecase.removeWatchLaterUseCase
import org.danieh.tmdb.domain.usecase.toggleWatchLaterUseCase
import org.danieh.tmdb.domain.usecase.updateWatchLaterNoteUseCase
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

class RemoveWatchLaterUseCaseTest {

    private val databaseScopeFake = DatabaseScopeFake()

    @Test
    fun `removing selected ids clears only those movies from the watch later list`() = runTest {
        databaseScopeFake.movieLocalDataSource.insertMovies(
            listOf(anyMovie(id = 1), anyMovie(id = 2), anyMovie(id = 3))
        )
        context(databaseScopeFake) {
            toggleWatchLaterUseCase(id = 1, isWatchLater = true)
            toggleWatchLaterUseCase(id = 2, isWatchLater = true)
            toggleWatchLaterUseCase(id = 3, isWatchLater = true)
        }

        context(databaseScopeFake) { removeWatchLaterUseCase(ids = listOf(1, 3)) }

        val watchLaterMovies = context(databaseScopeFake) { observeWatchLaterMoviesUseCase() }.first()
        assertEquals(listOf(2), watchLaterMovies.map { it.id })
    }

    @Test
    fun `removing a movie also drops its note`() = runTest {
        databaseScopeFake.movieLocalDataSource.insertMovies(listOf(anyMovie(id = 1)))
        context(databaseScopeFake) {
            toggleWatchLaterUseCase(id = 1, isWatchLater = true)
            updateWatchLaterNoteUseCase(id = 1, note = "wait for the sequel")
            removeWatchLaterUseCase(ids = listOf(1))
            toggleWatchLaterUseCase(id = 1, isWatchLater = true)
        }

        val watchLaterMovies = context(databaseScopeFake) { observeWatchLaterMoviesUseCase() }.first()
        assertEquals(listOf(""), watchLaterMovies.map { it.watchLaterNote })
    }

    @AfterTest
    fun after() = runTest { databaseScopeFake.cleanUpMovies() }
}
