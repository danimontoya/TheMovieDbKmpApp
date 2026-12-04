package org.danieh.tmdb.screen

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.performTextInput
import org.junit.Rule
import org.junit.Test
import kotlin.test.assertEquals

class WatchLaterNoteFieldTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val field get() = composeTestRule.onNode(hasSetTextAction())

    private fun fieldText(): String =
        field.fetchSemanticsNode().config[SemanticsProperties.EditableText].text

    @Test
    fun `a late echo of an earlier save does not overwrite newer typing`() {
        var note by mutableStateOf("")
        val saved = mutableListOf<String>()
        composeTestRule.setContent {
            WatchLaterNoteField(note = note, onNoteChanged = { saved += it })
        }

        field.performTextInput("ab")
        composeTestRule.mainClock.advanceTimeBy(NOTE_SAVE_DEBOUNCE_MS + 100)
        field.performTextInput("c")
        composeTestRule.mainClock.advanceTimeBy(NOTE_SAVE_DEBOUNCE_MS + 100)
        assertEquals(listOf("ab", "abc"), saved)

        // The database answers late: first the older save, then the newer one.
        note = "ab"
        composeTestRule.waitForIdle()
        assertEquals("abc", fieldText())

        note = "abc"
        composeTestRule.waitForIdle()
        assertEquals("abc", fieldText())
    }

    @Test
    fun `an echo arriving while typing does not drop characters`() {
        var note by mutableStateOf("")
        composeTestRule.setContent {
            WatchLaterNoteField(note = note, onNoteChanged = {})
        }

        field.performTextInput("ab")
        composeTestRule.mainClock.advanceTimeBy(NOTE_SAVE_DEBOUNCE_MS + 100)
        composeTestRule.mainClock.autoAdvance = false
        field.performTextInput("c")
        note = "ab" // echo of the first save arrives before "c" is saved
        composeTestRule.mainClock.advanceTimeByFrame()

        assertEquals("abc", fieldText())
    }

    @Test
    fun `external changes are shown when there is no unsaved edit`() {
        var note by mutableStateOf("recommended by Alex")
        composeTestRule.setContent {
            WatchLaterNoteField(note = note, onNoteChanged = {})
        }

        note = "" // e.g. "Clear notes" from multi-select
        composeTestRule.waitForIdle()

        assertEquals("", fieldText())
    }

    @Test
    fun `a pending edit is saved when the field leaves the screen before the debounce`() {
        var isVisible by mutableStateOf(true)
        val saved = mutableListOf<String>()
        composeTestRule.setContent {
            if (isVisible) WatchLaterNoteField(note = "", onNoteChanged = { saved += it })
        }

        composeTestRule.mainClock.autoAdvance = false
        field.performTextInput("great")
        composeTestRule.mainClock.advanceTimeByFrame()
        isVisible = false // e.g. back navigation 100ms after typing
        composeTestRule.mainClock.advanceTimeByFrame()

        assertEquals(listOf("great"), saved)
    }
}
