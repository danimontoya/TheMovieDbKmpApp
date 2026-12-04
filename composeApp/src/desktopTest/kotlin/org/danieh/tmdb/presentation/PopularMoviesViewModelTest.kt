package org.danieh.tmdb.presentation

import arrow.core.Either
import arrow.core.left
import arrow.core.right
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.danieh.tmdb.TestDispatcherProvider
import org.danieh.tmdb.domain.NetworkError
import org.danieh.tmdb.domain.model.MoviesPage
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

class PopularMoviesViewModelTest {

    private val testDispatcherProvider = TestDispatcherProvider()

    /** Records requested pages; each request waits on its own [CompletableDeferred] when [suspendPages] is set. */
    private class SyncMoviesFake(private val totalPages: Int = 3, private val suspendPages: Set<Int> = emptySet()) {
        val requestedPages = mutableListOf<Int>()
        val pending = mutableMapOf<Int, CompletableDeferred<Either<NetworkError, MoviesPage>>>()
        val failingPages = mutableSetOf<Int>()
        val throwingPages = mutableSetOf<Int>()

        fun page(page: Int) = MoviesPage(page = page, totalPages = totalPages, movies = emptyList())

        suspend fun sync(page: Int): Either<NetworkError, MoviesPage> {
            requestedPages += page
            if (page in suspendPages) {
                return CompletableDeferred<Either<NetworkError, MoviesPage>>()
                    .also { pending[page] = it }
                    .await()
            }
            if (page in throwingPages) throw IllegalStateException("disk I/O error")
            return if (page in failingPages) NetworkError.UnknownError.left() else page(page).right()
        }
    }

    private fun viewModel(
        syncMovies: SyncMoviesFake,
        events: MutableList<String> = mutableListOf()
    ) = PopularMoviesViewModel(
        syncMoviesUseCase = syncMovies::sync,
        syncGenresUseCase = { Unit.right() },
        observeMoviesUseCase = { events += "observe"; flowOf(emptyList()) },
        toggleWatchLaterUseCase = { _, _ -> Unit.right() },
        keepFirstPopularPageUseCase = { events += "keepFirstPage"; Unit.right() },
        dispatchers = testDispatcherProvider
    )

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
    fun `starts by dropping old pages then observes and syncs page 1`() = runTest {
        val syncMovies = SyncMoviesFake()
        val events = mutableListOf<String>()

        val viewModel = viewModel(syncMovies, events)

        assertEquals(listOf("keepFirstPage", "observe"), events)
        assertEquals(listOf(1), syncMovies.requestedPages)
        assertEquals(1, viewModel.viewState.value.loadedPage)
    }

    @Test
    fun `onLoadMore loads the next page each time`() = runTest {
        val syncMovies = SyncMoviesFake(totalPages = 5)
        val viewModel = viewModel(syncMovies)

        viewModel.onLoadMore()
        viewModel.onLoadMore()

        assertEquals(listOf(1, 2, 3), syncMovies.requestedPages)
        assertEquals(false, viewModel.viewState.value.isLoadingMore)
        assertEquals(false, viewModel.viewState.value.endReached)
    }

    @Test
    fun `onLoadMore is ignored before page 1 finishes`() = runTest {
        val syncMovies = SyncMoviesFake(suspendPages = setOf(1))
        val viewModel = viewModel(syncMovies)

        viewModel.onLoadMore()

        assertEquals(listOf(1), syncMovies.requestedPages)
    }

    @Test
    fun `onLoadMore is ignored while a page is loading`() = runTest {
        val syncMovies = SyncMoviesFake(suspendPages = setOf(2))
        val viewModel = viewModel(syncMovies)

        viewModel.onLoadMore()
        assertEquals(true, viewModel.viewState.value.isLoadingMore)
        viewModel.onLoadMore()

        assertEquals(listOf(1, 2), syncMovies.requestedPages)

        syncMovies.pending.getValue(2).complete(syncMovies.page(2).right())
        assertEquals(false, viewModel.viewState.value.isLoadingMore)
        viewModel.onLoadMore()
        assertEquals(listOf(1, 2, 3), syncMovies.requestedPages)
    }

    @Test
    fun `onLoadMore is ignored once the last page is loaded`() = runTest {
        val syncMovies = SyncMoviesFake(totalPages = 2)
        val viewModel = viewModel(syncMovies)

        viewModel.onLoadMore()
        assertEquals(true, viewModel.viewState.value.endReached)
        viewModel.onLoadMore()

        assertEquals(listOf(1, 2), syncMovies.requestedPages)
    }

    @Test
    fun `a single page means the end is reached after page 1`() = runTest {
        val syncMovies = SyncMoviesFake(totalPages = 1)
        val viewModel = viewModel(syncMovies)

        viewModel.onLoadMore()

        assertEquals(true, viewModel.viewState.value.endReached)
        assertEquals(listOf(1), syncMovies.requestedPages)
    }

    @Test
    fun `a failed page shows the error and the next call retries the same page`() = runTest {
        val syncMovies = SyncMoviesFake(totalPages = 5).apply { failingPages += 2 }
        val viewModel = viewModel(syncMovies)

        viewModel.onLoadMore()

        with(viewModel.viewState.value) {
            assertEquals(true, isLoadMoreError)
            assertEquals(false, isLoadingMore)
            assertEquals(false, isSyncMoviesError)
        }

        syncMovies.failingPages.clear()
        viewModel.onLoadMore()

        assertEquals(listOf(1, 2, 2), syncMovies.requestedPages)
        assertEquals(false, viewModel.viewState.value.isLoadMoreError)
        viewModel.onLoadMore()
        assertEquals(listOf(1, 2, 2, 3), syncMovies.requestedPages)
    }

    @Test
    fun `a local write failure while loading more shows the error and can be retried`() = runTest {
        val syncMovies = SyncMoviesFake(totalPages = 5).apply { throwingPages += 2 }
        val viewModel = viewModel(syncMovies)

        viewModel.onLoadMore()

        assertEquals(true, viewModel.viewState.value.isLoadMoreError)
        assertEquals(false, viewModel.viewState.value.isLoadingMore)

        syncMovies.throwingPages.clear()
        viewModel.onLoadMore()

        assertEquals(listOf(1, 2, 2), syncMovies.requestedPages)
        assertEquals(2, viewModel.viewState.value.loadedPage)
    }

    @Test
    fun `a failed page 1 does not allow loading more`() = runTest {
        val syncMovies = SyncMoviesFake().apply { failingPages += 1 }
        val viewModel = viewModel(syncMovies)

        viewModel.onLoadMore()

        assertEquals(true, viewModel.viewState.value.isSyncMoviesError)
        assertEquals(listOf(1), syncMovies.requestedPages)
    }
}
