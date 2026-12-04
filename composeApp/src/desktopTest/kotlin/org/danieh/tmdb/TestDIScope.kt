package org.danieh.tmdb

import arrow.core.Either
import arrow.core.right
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import org.danieh.tmdb.domain.DatabaseError
import org.danieh.tmdb.domain.NetworkError
import org.danieh.tmdb.domain.model.Movie
import org.danieh.tmdb.domain.model.MoviesPage
import org.danieh.tmdb.presentation.MovieDetailsViewModelFactory
import org.danieh.tmdb.presentation.PopularMoviesViewModelFactory
import org.danieh.tmdb.presentation.WatchLaterViewModelFactory
import org.danieh.tmdb.scope.ThreadingScope

interface TestDIScope : AppDIScope {

    override val popularMoviesViewModelFactory: PopularMoviesViewModelFactory
    override val movieDetailsViewModelFactory: MovieDetailsViewModelFactory
    override val watchLaterViewModelFactory: WatchLaterViewModelFactory

    companion object {
        operator fun invoke(
            threadingScope: ThreadingScope = ThreadingScope.invoke(TestDispatcherProvider()),
            syncMoviesUseCaseResult: Either<NetworkError, MoviesPage> =
                MoviesPage(page = 1, totalPages = 1, movies = emptyList()).right(),
            syncGenresUseCaseResult: Either<NetworkError, Unit> = Unit.right(),
            observeMoviesUseCaseResult: Flow<List<Movie>> = flowOf(emptyList()),
            syncMovieDetailsUseCaseResult: Either<NetworkError, Unit> = Unit.right(),
            observeMovieDetailsUseCaseResult: Flow<Movie?> = flowOf(null),
            observeWatchLaterMoviesUseCaseResult: Flow<List<Movie>> = flowOf(emptyList()),
            toggleWatchLaterUseCase: suspend (Int, Boolean) -> Either<DatabaseError, Unit> = { _, _ -> Unit.right() },
            updateWatchLaterNoteUseCase: suspend (Int, String) -> Either<DatabaseError, Unit> = { _, _ -> Unit.right() },
            removeWatchLaterUseCase: suspend (List<Int>) -> Either<DatabaseError, Unit> = { _ -> Unit.right() },
            clearWatchLaterNotesUseCase: suspend (List<Int>) -> Either<DatabaseError, Unit> = { _ -> Unit.right() },
        ): AppDIScope = object : AppDIScope {
            override val popularMoviesViewModelFactory: PopularMoviesViewModelFactory =
                PopularMoviesViewModelFactory(
                    syncMoviesUseCase = { syncMoviesUseCaseResult },
                    syncGenresUseCase = { syncGenresUseCaseResult },
                    observeMoviesUseCase = { observeMoviesUseCaseResult },
                    toggleWatchLaterUseCase = toggleWatchLaterUseCase,
                    keepFirstPopularPageUseCase = { Unit.right() },
                    dispatchers = threadingScope.dispatchers
                )

            override val movieDetailsViewModelFactory: MovieDetailsViewModelFactory =
                MovieDetailsViewModelFactory(
                    syncMovieDetailsUseCase = { syncMovieDetailsUseCaseResult },
                    observeMovieDetailsUseCase = { observeMovieDetailsUseCaseResult },
                    toggleWatchLaterUseCase = toggleWatchLaterUseCase,
                    updateWatchLaterNoteUseCase = updateWatchLaterNoteUseCase,
                    dispatchers = threadingScope.dispatchers
                )

            override val watchLaterViewModelFactory: WatchLaterViewModelFactory =
                WatchLaterViewModelFactory(
                    observeWatchLaterMoviesUseCase = { observeWatchLaterMoviesUseCaseResult },
                    toggleWatchLaterUseCase = toggleWatchLaterUseCase,
                    updateWatchLaterNoteUseCase = updateWatchLaterNoteUseCase,
                    removeWatchLaterUseCase = removeWatchLaterUseCase,
                    clearWatchLaterNotesUseCase = clearWatchLaterNotesUseCase,
                    dispatchers = threadingScope.dispatchers
                )
        }
    }
}
