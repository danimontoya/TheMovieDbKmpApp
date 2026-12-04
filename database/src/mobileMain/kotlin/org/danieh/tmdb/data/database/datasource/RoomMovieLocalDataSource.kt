package org.danieh.tmdb.data.database.datasource

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlin.time.Clock
import org.danieh.tmdb.data.database.dao.MovieDao
import org.danieh.tmdb.data.database.dao.WatchLaterDao
import org.danieh.tmdb.data.database.model.WatchLaterEntity
import org.danieh.tmdb.data.database.model.toDatabase
import org.danieh.tmdb.data.database.model.toDomain
import org.danieh.tmdb.domain.datasource.MovieLocalDataSource
import org.danieh.tmdb.domain.model.Movie

class RoomMovieLocalDataSource(
    private val movieDao: MovieDao,
    private val watchLaterDao: WatchLaterDao
) : MovieLocalDataSource {

    override suspend fun insertPopularMovies(movies: List<Movie>, startRank: Int, resetRanking: Boolean) =
        movieDao.insertPopularMovies(
            movies = movies.mapIndexed { index, movie -> movie.toDatabase(popularRank = startRank + index) },
            resetRanking = resetRanking
        )

    override suspend fun clearPopularRanksFrom(rank: Int) =
        movieDao.clearPopularRanksFrom(rank)

    override fun getPopularMovies(): Flow<List<Movie>> =
        movieDao.getPopularMovies().map { moviesWithGenres -> moviesWithGenres.map { it.toDomain() } }

    override fun getMovieById(id: Int): Flow<Movie?> =
        movieDao.getMovieWithGenres(id).map { movieWithGenres -> movieWithGenres?.toDomain() }

    override suspend fun updateMovie(id: Int, runtime: Int) =
        movieDao.updateMovie(id, runtime)

    override suspend fun setWatchLater(id: Int, isWatchLater: Boolean) =
        if (isWatchLater) {
            watchLaterDao.insert(WatchLaterEntity(movieId = id, addedAt = Clock.System.now().toEpochMilliseconds()))
        } else {
            watchLaterDao.delete(id)
        }

    override fun getWatchLaterMovies(): Flow<List<Movie>> =
        watchLaterDao.getWatchLaterMovies().map { moviesWithGenres -> moviesWithGenres.map { it.toDomain() } }

    override suspend fun setWatchLaterNote(id: Int, note: String) =
        watchLaterDao.updateNote(id, note)

    override suspend fun removeWatchLater(ids: List<Int>) =
        watchLaterDao.deleteAll(ids)

    override suspend fun clearWatchLaterNotes(ids: List<Int>) =
        watchLaterDao.clearNotes(ids)
}
