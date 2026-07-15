package org.danieh.tmdb.screen

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.danieh.tmdb.domain.model.anyMovie
import org.danieh.tmdb.presentation.WatchLaterViewState
import org.jetbrains.compose.ui.tooling.preview.Preview

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WatchLaterScreen(
    viewState: WatchLaterViewState,
    onMovieClicked: (Int) -> Unit,
    onBackButtonClicked: () -> Unit,
    onToggleWatchLater: (Int, Boolean) -> Unit = { _, _ -> }
) = Scaffold(
    topBar = {
        TopAppBar(
            title = { Text(text = "Watch Later") },
            navigationIcon = {
                IconButton(onClick = onBackButtonClicked) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back"
                    )
                }
            }
        )
    }
) { innerPadding ->
    Box(
        modifier = Modifier
            .padding(innerPadding)
            .fillMaxSize()
    ) {
        when {
            viewState.isLoading -> LoadingScreen()
            viewState.movies.isEmpty() -> WatchLaterEmpty()
            else -> MoviesGridAdaptive(
                movies = viewState.movies,
                onMovieClick = onMovieClicked,
                onToggleWatchLater = onToggleWatchLater
            )
        }
    }
}

@Composable
private fun WatchLaterEmpty() =
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Filled.Bookmarks,
                contentDescription = "No watch later movies",
                modifier = Modifier.size(48.dp),
            )
            Text(
                text = "No movies saved for later",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(6.dp),
            )
        }
    }

@Preview
@Composable
private fun WatchLaterScreenEmptyPreview() = MaterialTheme {
    WatchLaterScreen(
        viewState = WatchLaterViewState(movies = emptyList(), isLoading = false),
        onMovieClicked = {},
        onBackButtonClicked = {}
    )
}

@Preview
@Composable
private fun WatchLaterScreenPreview() = MaterialTheme {
    WatchLaterScreen(
        viewState = WatchLaterViewState(
            movies = listOf(anyMovie(id = 539972, isWatchLater = true)),
            isLoading = false
        ),
        onMovieClicked = {},
        onBackButtonClicked = {}
    )
}
