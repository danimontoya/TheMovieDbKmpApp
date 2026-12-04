package org.danieh.tmdb.presentation

import app.cash.turbine.test
import arrow.core.Either
import arrow.core.right
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.danieh.tmdb.TestDispatcherProvider
import org.danieh.tmdb.domain.DatabaseError
import org.danieh.tmdb.domain.model.anyMovie
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

class MovieDetailsViewModelTest {

    private val testDispatcherProvider = TestDispatcherProvider()

    @OptIn(ExperimentalCoroutinesApi::class)
    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcherProvider.Default)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `viewModel emits updated movie on observe`() = runTest {
        val movie = anyMovie(id = 1)

        val viewModel = MovieDetailsViewModel(
            movieId = 1,
            syncMovieDetailsUseCase = { Unit.right() },
            observeMovieDetailsUseCase = { flowOf(movie) },
            toggleWatchLaterUseCase = { _, _ -> Unit.right() },
            updateWatchLaterNoteUseCase = { _, _ -> Unit.right() },
            dispatchers = testDispatcherProvider
        )

        viewModel.viewState.test {
            assertEquals(movie, awaitItem().movie)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `onNoteChanged updates the emitted movie's note`() = runTest {
        val movie = anyMovie(id = 1, isWatchLater = true)
        val movieFlow = MutableStateFlow(movie)

        val viewModel = MovieDetailsViewModel(
            movieId = 1,
            syncMovieDetailsUseCase = { Unit.right() },
            observeMovieDetailsUseCase = { movieFlow },
            toggleWatchLaterUseCase = { _, _ -> Unit.right() },
            updateWatchLaterNoteUseCase = { id, note ->
                movieFlow.update { if (it.id == id) it.copy(watchLaterNote = note) else it }
                Unit.right()
            },
            dispatchers = testDispatcherProvider
        )

        viewModel.viewState.test {
            assertEquals(movie, awaitItem().movie)

            viewModel.onNoteChanged("wait for the sequel")

            assertEquals("wait for the sequel", awaitItem().movie?.watchLaterNote)
            cancelAndIgnoreRemainingEvents()
        }
    }
}
