package org.danieh.tmdb.screen

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Deselect
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.SpeakerNotesOff
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationEventHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import org.danieh.tmdb.domain.model.Movie
import org.danieh.tmdb.domain.model.anyMovie
import org.danieh.tmdb.presentation.WatchLaterViewState
import org.danieh.tmdb.screen.common.plus
import androidx.compose.ui.tooling.preview.Preview

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WatchLaterScreen(
    viewState: WatchLaterViewState,
    onMovieClicked: (Int) -> Unit,
    onBackButtonClicked: () -> Unit,
    onToggleWatchLater: (Int, Boolean) -> Unit = { _, _ -> },
    onNoteChanged: (Int, String) -> Unit = { _, _ -> },
    onEnterSelectionMode: () -> Unit = {},
    onExitSelectionMode: () -> Unit = {},
    onMovieLongPressed: (Int) -> Unit = {},
    onMovieSelectionToggled: (Int) -> Unit = {},
    onToggleSelectAll: () -> Unit = {},
    onRemoveSelected: () -> Unit = {},
    onClearNotesForSelected: () -> Unit = {}
) {
    // System back (and predictive back) cancels the selection instead of leaving the screen.
    NavigationEventHandler(
        state = rememberNavigationEventState(currentInfo = NavigationEventInfo.None),
        isBackEnabled = viewState.isSelectionMode,
        onBackCompleted = onExitSelectionMode
    )

    WatchLaterScaffold(
        viewState = viewState,
        onMovieClicked = onMovieClicked,
        onBackButtonClicked = onBackButtonClicked,
        onToggleWatchLater = onToggleWatchLater,
        onNoteChanged = onNoteChanged,
        onEnterSelectionMode = onEnterSelectionMode,
        onExitSelectionMode = onExitSelectionMode,
        onMovieLongPressed = onMovieLongPressed,
        onMovieSelectionToggled = onMovieSelectionToggled,
        onToggleSelectAll = onToggleSelectAll,
        onRemoveSelected = onRemoveSelected,
        onClearNotesForSelected = onClearNotesForSelected
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WatchLaterScaffold(
    viewState: WatchLaterViewState,
    onMovieClicked: (Int) -> Unit,
    onBackButtonClicked: () -> Unit,
    onToggleWatchLater: (Int, Boolean) -> Unit,
    onNoteChanged: (Int, String) -> Unit,
    onEnterSelectionMode: () -> Unit,
    onExitSelectionMode: () -> Unit,
    onMovieLongPressed: (Int) -> Unit,
    onMovieSelectionToggled: (Int) -> Unit,
    onToggleSelectAll: () -> Unit,
    onRemoveSelected: () -> Unit,
    onClearNotesForSelected: () -> Unit
) = Scaffold(
    contentWindowInsets = WindowInsets.safeDrawing,
    topBar = {
        if (viewState.isSelectionMode) {
            val allSelected = viewState.movies.isNotEmpty() &&
                viewState.selectedMovieIds.size == viewState.movies.size
            TopAppBar(
                title = { Text(text = "${viewState.selectedMovieIds.size} selected") },
                navigationIcon = {
                    IconButton(onClick = onExitSelectionMode) {
                        Icon(imageVector = Icons.Filled.Close, contentDescription = "Cancel selection")
                    }
                },
                actions = {
                    IconButton(onClick = onToggleSelectAll) {
                        Icon(
                            imageVector = if (allSelected) Icons.Filled.Deselect else Icons.Filled.SelectAll,
                            contentDescription = if (allSelected) "Deselect all" else "Select all"
                        )
                    }
                    IconButton(
                        onClick = onClearNotesForSelected,
                        enabled = viewState.selectedMovieIds.isNotEmpty()
                    ) {
                        Icon(imageVector = Icons.Filled.SpeakerNotesOff, contentDescription = "Clear notes")
                    }
                    IconButton(
                        onClick = onRemoveSelected,
                        enabled = viewState.selectedMovieIds.isNotEmpty() && !viewState.isRemoving
                    ) {
                        Icon(imageVector = Icons.Filled.DeleteSweep, contentDescription = "Remove selected")
                    }
                }
            )
        } else {
            TopAppBar(
                title = { Text(text = "Watch Later") },
                navigationIcon = {
                    IconButton(onClick = onBackButtonClicked) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                actions = {
                    if (viewState.movies.isNotEmpty()) {
                        IconButton(onClick = onEnterSelectionMode) {
                            Icon(imageVector = Icons.Filled.Checklist, contentDescription = "Select movies")
                        }
                    }
                }
            )
        }
    }
) { innerPadding ->
    when {
        viewState.isLoading -> LoadingScreen(modifier = Modifier.fillMaxSize().padding(innerPadding))
        viewState.movies.isEmpty() -> WatchLaterEmpty(modifier = Modifier.fillMaxSize().padding(innerPadding))
        else -> LazyColumn(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = innerPadding.plus(PaddingValues(16.dp)),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(viewState.movies, key = { movie -> movie.id }) { movie ->
                WatchLaterMovieRow(
                    movie = movie,
                    isSelectionMode = viewState.isSelectionMode,
                    isSelected = movie.id in viewState.selectedMovieIds,
                    onMovieClick = {
                        if (viewState.isSelectionMode) {
                            onMovieSelectionToggled(movie.id)
                        } else {
                            onMovieClicked(movie.id)
                        }
                    },
                    onMovieLongClick = { onMovieLongPressed(movie.id) },
                    onToggleWatchLater = { isWatchLater ->
                        onToggleWatchLater(
                            movie.id,
                            isWatchLater
                        )
                    },
                    onNoteChanged = { note -> onNoteChanged(movie.id, note) }
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun WatchLaterMovieRow(
    movie: Movie,
    isSelectionMode: Boolean,
    isSelected: Boolean,
    onMovieClick: () -> Unit,
    onMovieLongClick: () -> Unit,
    onToggleWatchLater: (Boolean) -> Unit,
    onNoteChanged: (String) -> Unit
) = Card(
    modifier = Modifier
        .fillMaxWidth()
        .combinedClickable(onClick = onMovieClick, onLongClick = onMovieLongClick),
    shape = RoundedCornerShape(8.dp),
    colors = if (isSelected) {
        CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
    } else {
        CardDefaults.cardColors()
    }
) {
    var isNotesExpanded by remember(movie.id) { mutableStateOf(movie.watchLaterNote.isNotEmpty()) }
    val chevronRotation by animateFloatAsState(targetValue = if (isNotesExpanded) 180f else 0f)

    Column(modifier = Modifier.padding(bottom = 12.dp)) {
        Box {
            MoviePoster(movie)
            if (isSelectionMode) {
                Checkbox(
                    checked = isSelected,
                    onCheckedChange = null,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 8.dp, end = 8.dp)
                )
            } else {
                IconButton(
                    onClick = { onToggleWatchLater(false) },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 8.dp, end = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Bookmark,
                        contentDescription = "Toggle Watch Later",
                        tint = Color.White
                    )
                }
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = movie.title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = movie.releaseDate.toString(),
                    style = MaterialTheme.typography.bodySmall
                )
            }
            IconButton(onClick = { isNotesExpanded = !isNotesExpanded }) {
                Icon(
                    imageVector = Icons.Filled.ExpandMore,
                    contentDescription = if (isNotesExpanded) "Hide Notes" else "Show Notes",
                    modifier = Modifier.graphicsLayer(rotationZ = chevronRotation)
                )
            }
        }
        AnimatedVisibility(visible = isNotesExpanded) {
            WatchLaterNoteField(
                note = movie.watchLaterNote,
                onNoteChanged = onNoteChanged,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
        }
    }
}

@Composable
private fun WatchLaterEmpty(modifier: Modifier = Modifier.fillMaxSize()) =
    Box(
        modifier = modifier,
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
            movies = listOf(
                anyMovie(id = 539972, isWatchLater = true),
                anyMovie(
                    id = 539973,
                    originalTitle = "Kraven the Hunter 2",
                    title = "Kraven the Hunter 2",
                    isWatchLater = true,
                    watchLaterNote = "recommended by Alex, wait for the sequel first"
                ),
            ),
            isLoading = false
        ),
        onMovieClicked = {},
        onBackButtonClicked = {}
    )
}
