package org.danieh.tmdb.domain.usecase

import arrow.core.Either
import org.danieh.tmdb.domain.DatabaseError
import org.danieh.tmdb.domain.catchDatabaseError
import org.danieh.tmdb.domain.scope.DatabaseScope

context(databaseScope: DatabaseScope)
suspend fun clearWatchLaterNotesUseCase(ids: List<Int>): Either<DatabaseError, Unit> =
    catchDatabaseError { databaseScope.movieLocalDataSource.clearWatchLaterNotes(ids) }
