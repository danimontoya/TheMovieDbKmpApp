package org.danieh.tmdb

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import org.danieh.tmdb.presentation.MovieDetailsViewModel
import org.danieh.tmdb.presentation.MovieDetailsViewModelFactory
import org.danieh.tmdb.presentation.PopularMoviesViewModel
import org.danieh.tmdb.presentation.PopularMoviesViewModelFactory
import org.danieh.tmdb.presentation.WatchLaterViewModel
import org.danieh.tmdb.presentation.WatchLaterViewModelFactory
import org.danieh.tmdb.screen.MovieDetails
import org.danieh.tmdb.screen.MovieDetailsScreen
import org.danieh.tmdb.screen.PopularMovies
import org.danieh.tmdb.screen.PopularMoviesScreen
import org.danieh.tmdb.screen.WatchLater
import org.danieh.tmdb.screen.WatchLaterScreen

@Composable
fun TheMovieApp(
    popularMoviesViewModelFactory: PopularMoviesViewModelFactory,
    movieDetailsViewModelFactory: MovieDetailsViewModelFactory,
    watchLaterViewModelFactory: WatchLaterViewModelFactory
) = MaterialTheme {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        val navController: NavHostController = rememberNavController()
        NavHost(
            navController = navController,
            startDestination = PopularMovies,
        ) {
            composable<PopularMovies> {
                val viewModel = viewModel<PopularMoviesViewModel>(
                    factory = popularMoviesViewModelFactory.create()
                )
                PopularMoviesScreen(
                    viewState = viewModel.viewState.collectAsStateWithLifecycle().value,
                    onMovieClicked = { movieId ->
                        navController.navigate(route = MovieDetails(movieId))
                    },
                    onToggleWatchLater = viewModel::onToggleWatchLater,
                    onWatchLaterClicked = { navController.navigate(route = WatchLater) },
                    onLoadMore = viewModel::onLoadMore
                )
            }
            composable<MovieDetails> {
                val viewModel = viewModel<MovieDetailsViewModel>(
                    factory = movieDetailsViewModelFactory.create(
                        movieId = it.toRoute<MovieDetails>().movieId
                    )
                )
                MovieDetailsScreen(
                    viewState = viewModel.viewState.collectAsStateWithLifecycle().value,
                    onBackButtonClicked = navController::navigateUp,
                    onToggleWatchLater = viewModel::onToggleWatchLater,
                    onNoteChanged = viewModel::onNoteChanged
                )
            }
            composable<WatchLater> {
                val viewModel = viewModel<WatchLaterViewModel>(
                    factory = watchLaterViewModelFactory.create()
                )
                WatchLaterScreen(
                    viewState = viewModel.viewState.collectAsStateWithLifecycle().value,
                    onMovieClicked = { movieId ->
                        navController.navigate(route = MovieDetails(movieId))
                    },
                    onBackButtonClicked = navController::navigateUp,
                    onToggleWatchLater = viewModel::onToggleWatchLater,
                    onNoteChanged = viewModel::onNoteChanged,
                    onEnterSelectionMode = viewModel::onEnterSelectionMode,
                    onExitSelectionMode = viewModel::onExitSelectionMode,
                    onMovieLongPressed = viewModel::onMovieLongPressed,
                    onMovieSelectionToggled = viewModel::onMovieSelectionToggled,
                    onToggleSelectAll = viewModel::onToggleSelectAll,
                    onRemoveSelected = viewModel::onRemoveSelected,
                    onClearNotesForSelected = viewModel::onClearNotesForSelected
                )
            }
        }
    }
}
