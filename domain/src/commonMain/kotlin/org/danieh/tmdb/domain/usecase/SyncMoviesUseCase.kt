package org.danieh.tmdb.domain.usecase

import arrow.core.Either
import org.danieh.tmdb.domain.NetworkError
import org.danieh.tmdb.domain.model.MoviesPage
import org.danieh.tmdb.domain.scope.DatabaseScope
import org.danieh.tmdb.domain.scope.NetworkScope

context(networkScope: NetworkScope, databaseScope: DatabaseScope)
suspend fun syncMoviesUseCase(page: Int): Either<NetworkError, MoviesPage> =
    networkScope.networkService.getPopularMovies(page)
        .onRight { moviesPage ->
            val movies = moviesPage.movies.distinctBy { (movie, _) -> movie.id }
            databaseScope.movieLocalDataSource.insertPopularMovies(
                movies = movies.map { (movie, _) -> movie },
                startRank = (page - 1) * MoviesPage.PAGE_SIZE,
                resetRanking = page == 1
            )
            movies.forEach { (movie, genreIds) ->
                genreIds.forEach { genreId ->
                    databaseScope.movieGenreCrossRefLocalDataSource.insertMovieGenreIds(
                        movieId = movie.id,
                        genreId = genreId
                    )
                }
            }
        }
