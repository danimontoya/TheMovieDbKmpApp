package org.danieh.tmdb.domain

import org.danieh.tmdb.domain.datasource.MovieLocalDataSource
import org.danieh.tmdb.domain.model.Movie

internal suspend fun MovieLocalDataSource.insertMovies(movies: List<Movie>) =
    insertPopularMovies(movies = movies, startRank = 0, resetRanking = false)
