package org.danieh.tmdb.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.danieh.tmdb.domain.model.Movie
import org.danieh.tmdb.scope.DispatcherProvider

class WatchLaterViewModel(
    observeWatchLaterMoviesUseCase: () -> Flow<List<Movie>>,
    private val toggleWatchLaterUseCase: suspend (Int, Boolean) -> Unit,
    private val updateWatchLaterNoteUseCase: suspend (Int, String) -> Unit,
    private val removeWatchLaterUseCase: suspend (List<Int>) -> Unit,
    private val clearWatchLaterNotesUseCase: suspend (List<Int>) -> Unit,
    private val dispatchers: DispatcherProvider
) : ViewModel() {

    val viewState = MutableStateFlow(
        WatchLaterViewState(movies = emptyList(), isLoading = true)
    )

    init {
        observeWatchLaterMoviesUseCase()
            .flowOn(dispatchers.Default)
            .onEach { movies ->
                viewState.update {
                    it.copy(movies = movies, isLoading = false)
                }
            }
            .catch { println("Error ${it.message}") }
            .launchIn(viewModelScope)
    }

    fun onToggleWatchLater(movieId: Int, isWatchLater: Boolean) =
        viewModelScope.launch {
            withContext(dispatchers.Default) { toggleWatchLaterUseCase(movieId, isWatchLater) }
        }

    fun onNoteChanged(movieId: Int, note: String) =
        viewModelScope.launch {
            withContext(dispatchers.Default) { updateWatchLaterNoteUseCase(movieId, note) }
        }

    fun onEnterSelectionMode() =
        viewState.update { it.copy(isSelectionMode = true) }

    fun onExitSelectionMode() =
        viewState.update { it.copy(isSelectionMode = false, selectedMovieIds = emptySet()) }

    fun onMovieLongPressed(movieId: Int) =
        viewState.update { it.copy(isSelectionMode = true, selectedMovieIds = it.selectedMovieIds + movieId) }

    fun onMovieSelectionToggled(movieId: Int) =
        viewState.update {
            val selectedMovieIds = it.selectedMovieIds
            it.copy(
                selectedMovieIds = if (movieId in selectedMovieIds) {
                    selectedMovieIds - movieId
                } else {
                    selectedMovieIds + movieId
                }
            )
        }

    fun onToggleSelectAll() =
        viewState.update {
            val allMovieIds = it.movies.map { movie -> movie.id }.toSet()
            it.copy(selectedMovieIds = if (it.selectedMovieIds == allMovieIds) emptySet() else allMovieIds)
        }

    fun onRemoveSelected() =
        viewModelScope.launch {
            val movieIds = viewState.value.selectedMovieIds.toList()
            withContext(dispatchers.Default) { removeWatchLaterUseCase(movieIds) }
            viewState.update { it.copy(isSelectionMode = false, selectedMovieIds = emptySet()) }
        }

    fun onClearNotesForSelected() =
        viewModelScope.launch {
            val movieIds = viewState.value.selectedMovieIds.toList()
            withContext(dispatchers.Default) { clearWatchLaterNotesUseCase(movieIds) }
        }
}

data class WatchLaterViewState(
    val movies: List<Movie>,
    val isLoading: Boolean,
    val isSelectionMode: Boolean = false,
    val selectedMovieIds: Set<Int> = emptySet(),
)

class WatchLaterViewModelFactory(
    private val observeWatchLaterMoviesUseCase: () -> Flow<List<Movie>>,
    private val toggleWatchLaterUseCase: suspend (Int, Boolean) -> Unit,
    private val updateWatchLaterNoteUseCase: suspend (Int, String) -> Unit,
    private val removeWatchLaterUseCase: suspend (List<Int>) -> Unit,
    private val clearWatchLaterNotesUseCase: suspend (List<Int>) -> Unit,
    private val dispatchers: DispatcherProvider
) {
    internal fun create(): ViewModelProvider.Factory =
        viewModelFactory {
            WatchLaterViewModel(
                observeWatchLaterMoviesUseCase = observeWatchLaterMoviesUseCase,
                toggleWatchLaterUseCase = toggleWatchLaterUseCase,
                updateWatchLaterNoteUseCase = updateWatchLaterNoteUseCase,
                removeWatchLaterUseCase = removeWatchLaterUseCase,
                clearWatchLaterNotesUseCase = clearWatchLaterNotesUseCase,
                dispatchers = dispatchers
            )
        }
}
