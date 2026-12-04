package org.danieh.tmdb.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import arrow.core.Either
import arrow.core.flatMap
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.danieh.tmdb.domain.DatabaseError
import org.danieh.tmdb.domain.NetworkError
import org.danieh.tmdb.domain.model.Movie
import org.danieh.tmdb.domain.model.MoviesPage
import org.danieh.tmdb.scope.DispatcherProvider

class PopularMoviesViewModel(
    private val syncMoviesUseCase: suspend (page: Int) -> Either<NetworkError, MoviesPage>,
    private val syncGenresUseCase: suspend () -> Either<NetworkError, Unit>,
    private val observeMoviesUseCase: () -> Flow<List<Movie>>,
    private val toggleWatchLaterUseCase: suspend (Int, Boolean) -> Either<DatabaseError, Unit>,
    private val keepFirstPopularPageUseCase: suspend () -> Either<DatabaseError, Unit>,
    private val dispatchers: DispatcherProvider
) : ViewModel() {

    val viewState = MutableStateFlow(
        PopularMoviesViewState(
            movies = emptyList(),
            isLoading = true,
            isSyncMoviesError = false,
            isSyncGenresError = false,
        )
    )

    init {
        viewModelScope.launch {
            // Before observing, so the pages of a previous session never show up: the list starts
            // again from page 1. If this fails, those pages show until page 1 resets the ranking.
            withContext(dispatchers.Default) { keepFirstPopularPageUseCase() }
            observeMovies()
            syncGenres()
        }
    }

    private fun observeMovies() =
        observeMoviesUseCase()
            .flowOn(dispatchers.Default)
            .onEach { movies ->
                viewState.update {
                    it.copy(
                        movies = movies,
                        isLoading = false
                    )
                }
            }
            .catch { println("Error ${it.message}") }
            .launchIn(viewModelScope)

    private fun syncGenres() = viewModelScope.launch {
        withContext(dispatchers.Default) { syncGenresUseCase() }
            .onRight { syncMovies() }
            .onLeft { viewState.update { it.copy(isSyncGenresError = true) } }
    }

    private fun syncMovies() =
        viewModelScope.launch {
            syncPage(1)
                .onRight(::onPageLoaded)
                .onLeft { viewState.update { it.copy(isSyncMoviesError = true) } }
        }

    /**
     * Loads the page after the last one loaded. Ignored while a page is loading, once the last page
     * is loaded or before page 1 finishes. On failure the list is kept and the next call retries.
     */
    fun onLoadMore() {
        val state = viewState.value
        if (state.loadedPage == 0 || state.isLoadingMore || state.endReached) return
        viewState.update { it.copy(isLoadingMore = true, isLoadMoreError = false) }
        viewModelScope.launch {
            syncPage(state.loadedPage + 1)
                .onRight(::onPageLoaded)
                .onLeft { viewState.update { it.copy(isLoadingMore = false, isLoadMoreError = true) } }
        }
    }

    /** A failed local write while storing the page counts as a failed load (cancellation is rethrown). */
    private suspend fun syncPage(page: Int): Either<Unit, MoviesPage> =
        Either.catch { withContext(dispatchers.Default) { syncMoviesUseCase(page) } }
            .onLeft { println("Error syncing page $page: ${it.message}") }
            .mapLeft { }
            .flatMap { result -> result.mapLeft { } }

    private fun onPageLoaded(page: MoviesPage) =
        viewState.update { it.copy(loadedPage = page.page, isLoadingMore = false, endReached = !page.hasMore) }

    fun onToggleWatchLater(movieId: Int, isWatchLater: Boolean) =
        viewModelScope.launch {
            withContext(dispatchers.Default) { toggleWatchLaterUseCase(movieId, isWatchLater) }
                .onLeft { viewState.update { it.copy(isDatabaseError = true) } }
        }
}

data class PopularMoviesViewState(
    val movies: List<Movie>,
    val isLoading: Boolean,
    val isSyncMoviesError: Boolean,
    val isSyncGenresError: Boolean,
    val isDatabaseError: Boolean = false,
    /** Last page synced successfully; 0 until page 1 finishes, which is when loading more starts. */
    val loadedPage: Int = 0,
    val isLoadingMore: Boolean = false,
    val endReached: Boolean = false,
    val isLoadMoreError: Boolean = false,
)

class PopularMoviesViewModelFactory(
    private val syncMoviesUseCase: suspend (page: Int) -> Either<NetworkError, MoviesPage>,
    private val syncGenresUseCase: suspend () -> Either<NetworkError, Unit>,
    private val observeMoviesUseCase: () -> Flow<List<Movie>>,
    private val toggleWatchLaterUseCase: suspend (Int, Boolean) -> Either<DatabaseError, Unit>,
    private val keepFirstPopularPageUseCase: suspend () -> Either<DatabaseError, Unit>,
    private val dispatchers: DispatcherProvider
) {
    internal fun create(): ViewModelProvider.Factory =
        viewModelFactory {
            PopularMoviesViewModel(
                syncMoviesUseCase = syncMoviesUseCase,
                syncGenresUseCase = syncGenresUseCase,
                observeMoviesUseCase = observeMoviesUseCase,
                toggleWatchLaterUseCase = toggleWatchLaterUseCase,
                keepFirstPopularPageUseCase = keepFirstPopularPageUseCase,
                dispatchers = dispatchers
            )
        }
}
