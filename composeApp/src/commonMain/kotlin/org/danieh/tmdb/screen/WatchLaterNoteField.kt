package org.danieh.tmdb.screen

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import kotlinx.coroutines.delay

internal const val NOTE_SAVE_DEBOUNCE_MS = 300L

/**
 * Holds its own local text state so typing doesn't fight the live Room-backed [note] Flow
 * re-emitting mid-edit; the debounced write only pushes upstream once typing pauses.
 *
 * - While there is an unsaved edit, upstream emissions of [note] are ignored, so a save that
 *   comes back from the database can't overwrite what was typed after it.
 * - After a save, emissions are ignored until the saved value comes back, so a late echo of an
 *   older save can't flash stale text either.
 * - Otherwise, upstream changes (e.g. "clear notes" from multi-select) are shown.
 * - If the field leaves composition (back navigation, collapsed panel, scrolled away) before the
 *   debounce fires, the pending edit is flushed instead of being lost.
 */
@Composable
fun WatchLaterNoteField(
    note: String,
    onNoteChanged: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var text by remember { mutableStateOf(note) }
    var hasPendingEdit by remember { mutableStateOf(false) }
    var awaitingEcho by remember { mutableStateOf<String?>(null) }
    val currentOnNoteChanged by rememberUpdatedState(onNoteChanged)
    val currentNote by rememberUpdatedState(note)

    LaunchedEffect(note) {
        when {
            hasPendingEdit -> Unit
            awaitingEcho != null -> if (note == awaitingEcho) awaitingEcho = null
            else -> text = note
        }
    }

    LaunchedEffect(text, hasPendingEdit) {
        if (hasPendingEdit) {
            delay(NOTE_SAVE_DEBOUNCE_MS)
            // If the text is already what upstream holds, no new emission will come back.
            awaitingEcho = text.takeIf { it != currentNote }
            currentOnNoteChanged(text)
            hasPendingEdit = false
        }
    }

    val currentText by rememberUpdatedState(text)
    val currentHasPendingEdit by rememberUpdatedState(hasPendingEdit)
    DisposableEffect(Unit) {
        onDispose {
            if (currentHasPendingEdit) currentOnNoteChanged(currentText)
        }
    }

    OutlinedTextField(
        value = text,
        onValueChange = {
            text = it
            hasPendingEdit = true
        },
        label = { Text("My Notes") },
        modifier = modifier.fillMaxWidth()
    )
}
