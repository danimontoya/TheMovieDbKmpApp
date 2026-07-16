package org.danieh.tmdb.domain.usecase

import org.danieh.tmdb.domain.scope.DatabaseScope

context(databaseScope: DatabaseScope)
suspend fun updateWatchLaterNoteUseCase(id: Int, note: String) =
    databaseScope.movieLocalDataSource.setWatchLaterNote(id, note)
