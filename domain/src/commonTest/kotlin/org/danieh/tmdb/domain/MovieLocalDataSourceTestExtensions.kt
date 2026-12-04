package org.danieh.tmdb.domain

import org.danieh.tmdb.domain.datasource.MovieLocalDataSource
import org.danieh.tmdb.domain.model.Movie

/** Stores [movies] as the first popular page, for tests that only need them to exist. */
internal suspend fun MovieLocalDataSource.insertMovies(movies: List<Movie>) =
    insertPopularMovies(movies = movies, startRank = 0, resetRanking = false)
