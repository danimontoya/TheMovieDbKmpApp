package org.danieh.tmdb.domain

import arrow.core.Either

sealed class DatabaseError {
    data object UnknownError : DatabaseError()
}

/**
 * Runs a local database write and turns any non-fatal failure (e.g. a SQLite exception)
 * into [DatabaseError] instead of letting it crash the caller. Cancellation is rethrown.
 */
internal inline fun <T> catchDatabaseError(block: () -> T): Either<DatabaseError, T> =
    Either.catch(block).mapLeft { DatabaseError.UnknownError }
