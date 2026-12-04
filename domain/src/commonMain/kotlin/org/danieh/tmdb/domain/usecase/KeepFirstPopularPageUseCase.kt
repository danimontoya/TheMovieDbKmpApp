package org.danieh.tmdb.domain.usecase

import arrow.core.Either
import org.danieh.tmdb.domain.DatabaseError
import org.danieh.tmdb.domain.catchDatabaseError
import org.danieh.tmdb.domain.model.MoviesPage
import org.danieh.tmdb.domain.scope.DatabaseScope

/**
 * Hides every cached popular movie beyond page 1, so a new session starts from page 1 (cached, if
 * offline) and paginates again instead of showing the pages loaded in a previous session.
 */
context(databaseScope: DatabaseScope)
suspend fun keepFirstPopularPageUseCase(): Either<DatabaseError, Unit> =
    catchDatabaseError { databaseScope.movieLocalDataSource.clearPopularRanksFrom(MoviesPage.PAGE_SIZE) }
