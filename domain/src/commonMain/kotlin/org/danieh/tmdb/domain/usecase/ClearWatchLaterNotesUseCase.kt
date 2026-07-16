package org.danieh.tmdb.domain.usecase

import org.danieh.tmdb.domain.scope.DatabaseScope

context(databaseScope: DatabaseScope)
suspend fun clearWatchLaterNotesUseCase(ids: List<Int>) =
    databaseScope.movieLocalDataSource.clearWatchLaterNotes(ids)
