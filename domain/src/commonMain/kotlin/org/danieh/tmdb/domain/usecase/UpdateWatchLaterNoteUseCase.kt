package org.danieh.tmdb.domain.usecase

import arrow.core.Either
import org.danieh.tmdb.domain.DatabaseError
import org.danieh.tmdb.domain.catchDatabaseError
import org.danieh.tmdb.domain.scope.DatabaseScope

context(databaseScope: DatabaseScope)
suspend fun updateWatchLaterNoteUseCase(id: Int, note: String): Either<DatabaseError, Unit> =
    catchDatabaseError { databaseScope.movieLocalDataSource.setWatchLaterNote(id, note) }
