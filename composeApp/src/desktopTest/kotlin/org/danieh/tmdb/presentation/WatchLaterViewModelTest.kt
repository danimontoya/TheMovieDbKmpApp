package org.danieh.tmdb.presentation

import app.cash.turbine.test
import arrow.core.Either
import arrow.core.left
import arrow.core.right
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.danieh.tmdb.TestDispatcherProvider
import org.danieh.tmdb.domain.DatabaseError
import org.danieh.tmdb.domain.model.Movie
import org.danieh.tmdb.domain.model.anyMovie
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

class WatchLaterViewModelTest {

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
    fun `viewModel emits watch later movies on observe`() = runTest {
        val movie = anyMovie(id = 1, isWatchLater = true)

        val viewModel = WatchLaterViewModel(
            observeWatchLaterMoviesUseCase = { flowOf(listOf(movie)) },
            toggleWatchLaterUseCase = { _, _ -> Unit.right() },
            updateWatchLaterNoteUseCase = { _, _ -> Unit.right() },
            removeWatchLaterUseCase = { _ -> Unit.right() },
            clearWatchLaterNotesUseCase = { _ -> Unit.right() },
            dispatchers = testDispatcherProvider
        )

        viewModel.viewState.test {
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
                Unit.right()
            },
            updateWatchLaterNoteUseCase = { _, _ -> Unit.right() },
            removeWatchLaterUseCase = { _ -> Unit.right() },
            clearWatchLaterNotesUseCase = { _ -> Unit.right() },
            dispatchers = testDispatcherProvider
        )

        viewModel.viewState.test {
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
            toggleWatchLaterUseCase = { _, _ -> Unit.right() },
            updateWatchLaterNoteUseCase = { id, note ->
                movies.update { list -> list.map { if (it.id == id) it.copy(watchLaterNote = note) else it } }
                Unit.right()
            },
            removeWatchLaterUseCase = { _ -> Unit.right() },
            clearWatchLaterNotesUseCase = { _ -> Unit.right() },
            dispatchers = testDispatcherProvider
        )

        viewModel.viewState.test {
            assertEquals(listOf(movie), awaitItem().movies)

            viewModel.onNoteChanged(movieId = 1, note = "recommended by Alex")

            assertEquals(
                listOf("recommended by Alex"),
                awaitItem().movies.map { it.watchLaterNote })
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `onMovieLongPressed enters selection mode and selects the movie`() = runTest {
        val viewModel = watchLaterViewModel()

        viewModel.onMovieLongPressed(movieId = 1)

        assertEquals(true, viewModel.viewState.value.isSelectionMode)
        assertEquals(setOf(1), viewModel.viewState.value.selectedMovieIds)
    }

    @Test
    fun `onMovieSelectionToggled adds and removes ids from the selection`() = runTest {
        val viewModel = watchLaterViewModel()
        viewModel.onMovieLongPressed(movieId = 1)

        viewModel.onMovieSelectionToggled(movieId = 2)
        assertEquals(setOf(1, 2), viewModel.viewState.value.selectedMovieIds)

        viewModel.onMovieSelectionToggled(movieId = 1)
        assertEquals(setOf(2), viewModel.viewState.value.selectedMovieIds)
    }

    @Test
    fun `onToggleSelectAll selects every movie then deselects on second call`() = runTest {
        val movie1 = anyMovie(id = 1, isWatchLater = true)
        val movie2 = anyMovie(id = 2, isWatchLater = true)
        val viewModel =
            watchLaterViewModel(observeWatchLaterMoviesUseCase = { flowOf(listOf(movie1, movie2)) })

        viewModel.viewState.test {
            assertEquals(listOf(1, 2), awaitItem().movies.map { it.id })

            viewModel.onToggleSelectAll()
            assertEquals(setOf(1, 2), awaitItem().selectedMovieIds)

            viewModel.onToggleSelectAll()
            assertEquals(emptySet<Int>(), awaitItem().selectedMovieIds)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `onExitSelectionMode clears the selection and leaves selection mode`() = runTest {
        val viewModel = watchLaterViewModel()
        viewModel.onMovieLongPressed(movieId = 1)

        viewModel.onExitSelectionMode()

        assertEquals(false, viewModel.viewState.value.isSelectionMode)
        assertEquals(emptySet<Int>(), viewModel.viewState.value.selectedMovieIds)
    }

    @Test
    fun `onRemoveSelected removes the selected movies and exits selection mode`() = runTest {
        val movie1 = anyMovie(id = 1, isWatchLater = true)
        val movie2 = anyMovie(id = 2, isWatchLater = true)
        val movies = MutableStateFlow(listOf(movie1, movie2))
        var removedIds: List<Int>? = null

        val viewModel = watchLaterViewModel(
            observeWatchLaterMoviesUseCase = { movies },
            removeWatchLaterUseCase = { ids ->
                removedIds = ids
                movies.update { list -> list.filterNot { it.id in ids } }
                Unit.right()
            }
        )

        viewModel.viewState.test {
            assertEquals(listOf(1, 2), awaitItem().movies.map { it.id })

            viewModel.onMovieLongPressed(movieId = 1)
            assertEquals(setOf(1), awaitItem().selectedMovieIds)

            viewModel.onRemoveSelected()
            val state = expectMostRecentItem()

            assertEquals(listOf(2), state.movies.map { it.id })
            assertEquals(listOf(1), removedIds)
            assertEquals(false, state.isSelectionMode)
            assertEquals(emptySet<Int>(), state.selectedMovieIds)
            assertEquals(false, state.isRemoving)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `onClearNotesForSelected clears notes without leaving selection mode`() = runTest {
        val movie = anyMovie(id = 1, isWatchLater = true, watchLaterNote = "recommended by Alex")
        val movies = MutableStateFlow(listOf(movie))
        var clearedIds: List<Int>? = null

        val viewModel = watchLaterViewModel(
            observeWatchLaterMoviesUseCase = { movies },
            clearWatchLaterNotesUseCase = { ids ->
                clearedIds = ids
                movies.update { list -> list.map { if (it.id in ids) it.copy(watchLaterNote = "") else it } }
                Unit.right()
            }
        )

        viewModel.viewState.test {
            assertEquals(listOf("recommended by Alex"), awaitItem().movies.map { it.watchLaterNote })

            viewModel.onMovieLongPressed(movieId = 1)
            assertEquals(setOf(1), awaitItem().selectedMovieIds)

            viewModel.onClearNotesForSelected()
            assertEquals(listOf(""), awaitItem().movies.map { it.watchLaterNote })

            assertEquals(listOf(1), clearedIds)
            assertEquals(true, viewModel.viewState.value.isSelectionMode)
            assertEquals(setOf(1), viewModel.viewState.value.selectedMovieIds)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `selection drops movies that leave the list and exits when the list is empty`() = runTest {
        val movies = MutableStateFlow((1..3).map { anyMovie(id = it, isWatchLater = true) })
        val viewModel = watchLaterViewModel(observeWatchLaterMoviesUseCase = { movies })
        viewModel.onMovieLongPressed(movieId = 1)
        viewModel.onMovieSelectionToggled(movieId = 2)

        movies.update { list -> list.filterNot { it.id == 2 } }
        assertEquals(setOf(1), viewModel.viewState.value.selectedMovieIds)
        assertEquals(true, viewModel.viewState.value.isSelectionMode)

        movies.update { emptyList() }
        assertEquals(emptySet<Int>(), viewModel.viewState.value.selectedMovieIds)
        assertEquals(false, viewModel.viewState.value.isSelectionMode)
    }

    @Test
    fun `movies selected while a remove is running stay selected`() = runTest {
        val movies = MutableStateFlow((1..3).map { anyMovie(id = it, isWatchLater = true) })
        val removeGate = CompletableDeferred<Unit>()
        val removeCalls = mutableListOf<List<Int>>()
        val viewModel = watchLaterViewModel(
            observeWatchLaterMoviesUseCase = { movies },
            removeWatchLaterUseCase = { ids ->
                removeCalls += ids
                removeGate.await()
                movies.update { list -> list.filterNot { it.id in ids } }
                Unit.right()
            }
        )
        viewModel.onMovieLongPressed(movieId = 1)

        viewModel.onRemoveSelected()
        assertEquals(true, viewModel.viewState.value.isRemoving)
        viewModel.onRemoveSelected() // a second tap while removing is ignored
        viewModel.onMovieSelectionToggled(movieId = 3)
        removeGate.complete(Unit)

        assertEquals(listOf(listOf(1)), removeCalls)
        assertEquals(setOf(3), viewModel.viewState.value.selectedMovieIds)
        assertEquals(true, viewModel.viewState.value.isSelectionMode)
        assertEquals(false, viewModel.viewState.value.isRemoving)
    }

    @Test
    fun `a failed database write is reported in the view state`() = runTest {
        val viewModel = watchLaterViewModel(
            toggleWatchLaterUseCase = { _, _ -> DatabaseError.UnknownError.left() }
        )

        viewModel.onToggleWatchLater(movieId = 1, isWatchLater = false)

        assertEquals(true, viewModel.viewState.value.isDatabaseError)
    }

    private fun watchLaterViewModel(
        observeWatchLaterMoviesUseCase: () -> Flow<List<Movie>> = { flowOf(emptyList()) },
        toggleWatchLaterUseCase: suspend (Int, Boolean) -> Either<DatabaseError, Unit> = { _, _ -> Unit.right() },
        updateWatchLaterNoteUseCase: suspend (Int, String) -> Either<DatabaseError, Unit> = { _, _ -> Unit.right() },
        removeWatchLaterUseCase: suspend (List<Int>) -> Either<DatabaseError, Unit> = { _ -> Unit.right() },
        clearWatchLaterNotesUseCase: suspend (List<Int>) -> Either<DatabaseError, Unit> = { _ -> Unit.right() },
    ) = WatchLaterViewModel(
        observeWatchLaterMoviesUseCase = observeWatchLaterMoviesUseCase,
        toggleWatchLaterUseCase = toggleWatchLaterUseCase,
        updateWatchLaterNoteUseCase = updateWatchLaterNoteUseCase,
        removeWatchLaterUseCase = removeWatchLaterUseCase,
        clearWatchLaterNotesUseCase = clearWatchLaterNotesUseCase,
        dispatchers = testDispatcherProvider
    )
}
