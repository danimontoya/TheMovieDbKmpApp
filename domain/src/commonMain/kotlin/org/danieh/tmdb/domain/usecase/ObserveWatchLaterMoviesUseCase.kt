package org.danieh.tmdb.domain.usecase

import kotlinx.coroutines.flow.Flow
import org.danieh.tmdb.domain.model.Movie
import org.danieh.tmdb.domain.scope.DatabaseScope

context(databaseScope: DatabaseScope)
fun observeWatchLaterMoviesUseCase(): Flow<List<Movie>> =
    databaseScope.movieLocalDataSource.getWatchLaterMovies()
