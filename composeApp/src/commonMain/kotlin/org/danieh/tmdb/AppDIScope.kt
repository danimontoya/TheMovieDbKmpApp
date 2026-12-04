package org.danieh.tmdb

import org.danieh.tmdb.data.network.KtorNetworkService
import org.danieh.tmdb.data.network.httpClient
import org.danieh.tmdb.domain.scope.DatabaseScope
import org.danieh.tmdb.domain.scope.NetworkScope
import org.danieh.tmdb.domain.usecase.clearWatchLaterNotesUseCase
import org.danieh.tmdb.domain.usecase.keepFirstPopularPageUseCase
import org.danieh.tmdb.domain.usecase.observeMovieDetailsUseCase
import org.danieh.tmdb.domain.usecase.observePopularMovies
import org.danieh.tmdb.domain.usecase.observeWatchLaterMoviesUseCase
import org.danieh.tmdb.domain.usecase.removeWatchLaterUseCase
import org.danieh.tmdb.domain.usecase.syncGenresUseCase
import org.danieh.tmdb.domain.usecase.syncMovieDetailsUseCase
import org.danieh.tmdb.domain.usecase.syncMoviesUseCase
import org.danieh.tmdb.domain.usecase.toggleWatchLaterUseCase
import org.danieh.tmdb.domain.usecase.updateWatchLaterNoteUseCase
import org.danieh.tmdb.presentation.MovieDetailsViewModelFactory
import org.danieh.tmdb.presentation.PopularMoviesViewModelFactory
import org.danieh.tmdb.presentation.WatchLaterViewModelFactory
import org.danieh.tmdb.scope.AppDispatcherProvider
import org.danieh.tmdb.scope.ThreadingScope

interface AppDIScope {

    val popularMoviesViewModelFactory: PopularMoviesViewModelFactory
    val movieDetailsViewModelFactory: MovieDetailsViewModelFactory
    val watchLaterViewModelFactory: WatchLaterViewModelFactory

    companion object {
        operator fun invoke(
            threadingScope: ThreadingScope = ThreadingScope.invoke(AppDispatcherProvider()),
            networkScope: NetworkScope = NetworkScope.invoke(KtorNetworkService(httpClient)),
            databaseScope: DatabaseScope
        ): AppDIScope = object : AppDIScope {
            override val popularMoviesViewModelFactory: PopularMoviesViewModelFactory =
                context(threadingScope, networkScope, databaseScope) {
                    PopularMoviesViewModelFactory(
                        syncMoviesUseCase = { page -> syncMoviesUseCase(page) },
                        syncGenresUseCase = { syncGenresUseCase() },
                        observeMoviesUseCase = { observePopularMovies() },
                        toggleWatchLaterUseCase = { id, isWatchLater -> toggleWatchLaterUseCase(id, isWatchLater) },
                        keepFirstPopularPageUseCase = { keepFirstPopularPageUseCase() },
                        dispatchers = threadingScope.dispatchers
                    )
                }

            override val movieDetailsViewModelFactory: MovieDetailsViewModelFactory =
                context(threadingScope, networkScope, databaseScope) {
                    MovieDetailsViewModelFactory(
                        syncMovieDetailsUseCase = { movieId -> syncMovieDetailsUseCase(id = movieId) },
                        observeMovieDetailsUseCase = { movieId -> observeMovieDetailsUseCase(id = movieId) },
                        toggleWatchLaterUseCase = { id, isWatchLater -> toggleWatchLaterUseCase(id, isWatchLater) },
                        updateWatchLaterNoteUseCase = { id, note -> updateWatchLaterNoteUseCase(id, note) },
                        dispatchers = threadingScope.dispatchers
                    )
                }

            override val watchLaterViewModelFactory: WatchLaterViewModelFactory =
                context(threadingScope, databaseScope) {
                    WatchLaterViewModelFactory(
                        observeWatchLaterMoviesUseCase = { observeWatchLaterMoviesUseCase() },
                        toggleWatchLaterUseCase = { id, isWatchLater -> toggleWatchLaterUseCase(id, isWatchLater) },
                        updateWatchLaterNoteUseCase = { id, note -> updateWatchLaterNoteUseCase(id, note) },
                        removeWatchLaterUseCase = { ids -> removeWatchLaterUseCase(ids) },
                        clearWatchLaterNotesUseCase = { ids -> clearWatchLaterNotesUseCase(ids) },
                        dispatchers = threadingScope.dispatchers
                    )
                }
        }
    }
}
