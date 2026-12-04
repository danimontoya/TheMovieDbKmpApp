package org.danieh.tmdb.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import arrow.core.Either
import kotlinx.coroutines.NonCancellable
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
import org.danieh.tmdb.domain.model.Movie
import org.danieh.tmdb.scope.DispatcherProvider

class WatchLaterViewModel(
    observeWatchLaterMoviesUseCase: () -> Flow<List<Movie>>,
    private val toggleWatchLaterUseCase: suspend (Int, Boolean) -> Either<DatabaseError, Unit>,
    private val updateWatchLaterNoteUseCase: suspend (Int, String) -> Either<DatabaseError, Unit>,
    private val removeWatchLaterUseCase: suspend (List<Int>) -> Either<DatabaseError, Unit>,
    private val clearWatchLaterNotesUseCase: suspend (List<Int>) -> Either<DatabaseError, Unit>,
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
                    // Drop selected ids that are no longer in the list, and leave selection mode
                    // once there is nothing left to select.
                    val movieIds = movies.map { movie -> movie.id }.toSet()
                    it.copy(
                        movies = movies,
                        isLoading = false,
                        isSelectionMode = it.isSelectionMode && movies.isNotEmpty(),
                        selectedMovieIds = it.selectedMovieIds intersect movieIds
                    )
                }
            }
            .catch { println("Error ${it.message}") }
            .launchIn(viewModelScope)
    }

    fun onToggleWatchLater(movieId: Int, isWatchLater: Boolean) =
        viewModelScope.launch {
            withContext(dispatchers.Default) { toggleWatchLaterUseCase(movieId, isWatchLater) }
                .onLeft { onDatabaseError() }
        }

    /**
     * The note field flushes its last edit when it leaves the screen, so the write must finish
     * even if this ViewModel is cleared right after (e.g. on back navigation).
     */
    fun onNoteChanged(movieId: Int, note: String) =
        viewModelScope.launch {
            withContext(NonCancellable + dispatchers.Default) { updateWatchLaterNoteUseCase(movieId, note) }
                .onLeft { onDatabaseError() }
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

    fun onRemoveSelected() {
        val state = viewState.value
        if (state.isRemoving || state.selectedMovieIds.isEmpty()) return
        val movieIds = state.selectedMovieIds
        viewState.update { it.copy(isRemoving = true) }
        viewModelScope.launch {
            withContext(dispatchers.Default) { removeWatchLaterUseCase(movieIds.toList()) }
                .onLeft { onDatabaseError() }
            // Only drop what was removed: anything selected while the remove ran stays selected.
            viewState.update {
                val remaining = it.selectedMovieIds - movieIds
                it.copy(
                    isRemoving = false,
                    selectedMovieIds = remaining,
                    isSelectionMode = it.isSelectionMode && remaining.isNotEmpty()
                )
            }
        }
    }

    fun onClearNotesForSelected() =
        viewModelScope.launch {
            val movieIds = viewState.value.selectedMovieIds.toList()
            withContext(dispatchers.Default) { clearWatchLaterNotesUseCase(movieIds) }
                .onLeft { onDatabaseError() }
        }

    private fun onDatabaseError() = viewState.update { it.copy(isDatabaseError = true) }
}

data class WatchLaterViewState(
    val movies: List<Movie>,
    val isLoading: Boolean,
    val isSelectionMode: Boolean = false,
    val selectedMovieIds: Set<Int> = emptySet(),
    val isRemoving: Boolean = false,
    val isDatabaseError: Boolean = false,
)

class WatchLaterViewModelFactory(
    private val observeWatchLaterMoviesUseCase: () -> Flow<List<Movie>>,
    private val toggleWatchLaterUseCase: suspend (Int, Boolean) -> Either<DatabaseError, Unit>,
    private val updateWatchLaterNoteUseCase: suspend (Int, String) -> Either<DatabaseError, Unit>,
    private val removeWatchLaterUseCase: suspend (List<Int>) -> Either<DatabaseError, Unit>,
    private val clearWatchLaterNotesUseCase: suspend (List<Int>) -> Either<DatabaseError, Unit>,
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
