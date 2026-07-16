package org.danieh.tmdb.screen

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import kotlinx.coroutines.delay

private const val NOTE_SAVE_DEBOUNCE_MS = 300L

/**
 * Holds its own local text state so typing doesn't fight the live Room-backed [note] Flow
 * re-emitting mid-edit; the debounced write only pushes upstream once typing pauses.
 */
@Composable
fun WatchLaterNoteField(
    note: String,
    onNoteChanged: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var text by remember(note) { mutableStateOf(note) }

    LaunchedEffect(text) {
        if (text != note) {
            delay(NOTE_SAVE_DEBOUNCE_MS)
            onNoteChanged(text)
        }
    }

    OutlinedTextField(
        value = text,
        onValueChange = { text = it },
        label = { Text("My Notes") },
        modifier = modifier.fillMaxWidth()
    )
}
