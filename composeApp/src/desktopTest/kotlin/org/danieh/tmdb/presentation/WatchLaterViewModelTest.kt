package org.danieh.tmdb.presentation

import app.cash.turbine.test
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.runTest
import org.danieh.tmdb.TestDispatcherProvider
import org.danieh.tmdb.domain.model.Movie
import org.danieh.tmdb.domain.model.anyMovie
import kotlin.test.Test
import kotlin.test.assertEquals

class WatchLaterViewModelTest {

    private val testDispatcherProvider = TestDispatcherProvider()

    @Test
    fun `viewModel emits watch later movies on observe`() = runTest {
        val movie = anyMovie(id = 1, isWatchLater = true)

        val viewModel = WatchLaterViewModel(
            observeWatchLaterMoviesUseCase = { flowOf(listOf(movie)) },
            toggleWatchLaterUseCase = { _, _ -> },
            updateWatchLaterNoteUseCase = { _, _ -> },
            dispatchers = testDispatcherProvider
        )

        viewModel.viewState.test {
            assertEquals(true, awaitItem().isLoading)
            val loaded = awaitItem()
            assertEquals(false, loaded.isLoading)
            assertEquals(listOf(movie), loaded.movies)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `onToggleWatchLater removing a movie updates the emitted list`() = runTest {
        val movie = anyMovie(id = 1, isWatchLater = true)
        val movies = MutableStateFlow(listOf(movie))

        val viewModel = WatchLaterViewModel(
            observeWatchLaterMoviesUseCase = { movies },
            toggleWatchLaterUseCase = { id, isWatchLater ->
                movies.update { list ->
                    if (isWatchLater) list else list.filterNot { it.id == id }
                }
            },
            updateWatchLaterNoteUseCase = { _, _ -> },
            dispatchers = testDispatcherProvider
        )

        viewModel.viewState.test {
            assertEquals(true, awaitItem().isLoading)
            assertEquals(listOf(movie), awaitItem().movies)

            viewModel.onToggleWatchLater(movieId = 1, isWatchLater = false)

            assertEquals(emptyList<Movie>(), awaitItem().movies)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `onNoteChanged updates the emitted movie's note`() = runTest {
        val movie = anyMovie(id = 1, isWatchLater = true)
        val movies = MutableStateFlow(listOf(movie))

        val viewModel = WatchLaterViewModel(
            observeWatchLaterMoviesUseCase = { movies },
            toggleWatchLaterUseCase = { _, _ -> },
            updateWatchLaterNoteUseCase = { id, note ->
                movies.update { list -> list.map { if (it.id == id) it.copy(watchLaterNote = note) else it } }
            },
            dispatchers = testDispatcherProvider
        )

        viewModel.viewState.test {
            assertEquals(true, awaitItem().isLoading)
            assertEquals(listOf(movie), awaitItem().movies)

            viewModel.onNoteChanged(movieId = 1, note = "recommended by Alex")

            assertEquals(listOf("recommended by Alex"), awaitItem().movies.map { it.watchLaterNote })
            cancelAndIgnoreRemainingEvents()
        }
    }
}
