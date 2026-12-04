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

class ToggleWatchLaterUseCaseTest {

    private val databaseScopeFake = DatabaseScopeFake()

    @Test
    fun `toggling watch later on adds the movie to the watch later list`() = runTest {
        databaseScopeFake.movieLocalDataSource.insertMovies(listOf(anyMovie(id = 1)))

        context(databaseScopeFake) { toggleWatchLaterUseCase(id = 1, isWatchLater = true) }

        val watchLaterMovies = context(databaseScopeFake) { observeWatchLaterMoviesUseCase() }.first()
        assertEquals(listOf(1), watchLaterMovies.map { it.id })
    }

    @Test
    fun `toggling watch later off removes the movie from the watch later list`() = runTest {
        databaseScopeFake.movieLocalDataSource.insertMovies(listOf(anyMovie(id = 1, isWatchLater = true)))

        context(databaseScopeFake) { toggleWatchLaterUseCase(id = 1, isWatchLater = false) }

        val watchLaterMovies = context(databaseScopeFake) { observeWatchLaterMoviesUseCase() }.first()
        assertEquals(emptyList(), watchLaterMovies)
    }

    @Test
    fun `removing a movie and adding it again starts with an empty note`() = runTest {
        databaseScopeFake.movieLocalDataSource.insertMovies(listOf(anyMovie(id = 1)))
        context(databaseScopeFake) {
            toggleWatchLaterUseCase(id = 1, isWatchLater = true)
            updateWatchLaterNoteUseCase(id = 1, note = "wait for the sequel")
            toggleWatchLaterUseCase(id = 1, isWatchLater = false)
            toggleWatchLaterUseCase(id = 1, isWatchLater = true)
        }

        val watchLaterMovies = context(databaseScopeFake) { observeWatchLaterMoviesUseCase() }.first()
        assertEquals(listOf(""), watchLaterMovies.map { it.watchLaterNote })
    }

    @AfterTest
    fun after() = runTest { databaseScopeFake.cleanUpMovies() }
}
