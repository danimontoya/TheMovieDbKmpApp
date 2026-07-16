package org.danieh.tmdb.domain.usecase

import org.danieh.tmdb.domain.scope.DatabaseScope

context(databaseScope: DatabaseScope)
suspend fun removeWatchLaterUseCase(ids: List<Int>) =
    databaseScope.movieLocalDataSource.removeWatchLater(ids)
