package org.danieh.tmdb.domain.usecase

import arrow.core.Either
import org.danieh.tmdb.domain.DatabaseError
import org.danieh.tmdb.domain.catchDatabaseError
import org.danieh.tmdb.domain.model.MoviesPage
import org.danieh.tmdb.domain.scope.DatabaseScope

context(databaseScope: DatabaseScope)
suspend fun keepFirstPopularPageUseCase(): Either<DatabaseError, Unit> =
    catchDatabaseError { databaseScope.movieLocalDataSource.clearPopularRanksFrom(MoviesPage.PAGE_SIZE) }
