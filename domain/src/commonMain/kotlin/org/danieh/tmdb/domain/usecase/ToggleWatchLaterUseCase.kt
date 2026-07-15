package org.danieh.tmdb.domain.usecase

import org.danieh.tmdb.domain.scope.DatabaseScope

context(databaseScope: DatabaseScope)
suspend fun toggleWatchLaterUseCase(id: Int, isWatchLater: Boolean) =
    databaseScope.movieLocalDataSource.setWatchLater(id, isWatchLater)
