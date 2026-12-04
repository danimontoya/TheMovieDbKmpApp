package org.danieh.tmdb.domain

import arrow.core.left
import kotlinx.coroutines.test.runTest
import org.danieh.tmdb.domain.datasource.InMemoryGenreLocalDataSource
import org.danieh.tmdb.domain.datasource.InMemoryMovieGenreCrossRefLocalDataSource
import org.danieh.tmdb.domain.scope.DatabaseScope
import org.danieh.tmdb.domain.usecase.clearWatchLaterNotesUseCase
import org.danieh.tmdb.domain.usecase.removeWatchLaterUseCase
import org.danieh.tmdb.domain.usecase.toggleWatchLaterUseCase
import org.danieh.tmdb.domain.usecase.updateWatchLaterNoteUseCase
import kotlin.test.Test
import kotlin.test.assertEquals

class WatchLaterUseCasesErrorTest {

    private val failingScope = DatabaseScope.invoke(
        movieLocalDataSource = FailingMovieLocalDataSource(),
        movieGenreCrossRefLocalDataSource = InMemoryMovieGenreCrossRefLocalDataSource(),
        genreLocalDataSource = InMemoryGenreLocalDataSource()
    )

    @Test
    fun `watch later writes return a DatabaseError instead of throwing`() = runTest {
        val expected = DatabaseError.UnknownError.left()
        context(failingScope) {
            assertEquals(expected, toggleWatchLaterUseCase(id = 1, isWatchLater = true))
            assertEquals(expected, updateWatchLaterNoteUseCase(id = 1, note = "note"))
            assertEquals(expected, removeWatchLaterUseCase(ids = listOf(1)))
            assertEquals(expected, clearWatchLaterNotesUseCase(ids = listOf(1)))
        }
    }
}
