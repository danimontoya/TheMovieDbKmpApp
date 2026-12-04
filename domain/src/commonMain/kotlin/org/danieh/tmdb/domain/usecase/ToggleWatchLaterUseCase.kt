package org.danieh.tmdb.domain.usecase

import arrow.core.Either
import org.danieh.tmdb.domain.DatabaseError
import org.danieh.tmdb.domain.catchDatabaseError
import org.danieh.tmdb.domain.scope.DatabaseScope

context(databaseScope: DatabaseScope)
suspend fun toggleWatchLaterUseCase(id: Int, isWatchLater: Boolean): Either<DatabaseError, Unit> =
    catchDatabaseError { databaseScope.movieLocalDataSource.setWatchLater(id, isWatchLater) }
