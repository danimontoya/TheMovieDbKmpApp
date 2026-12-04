package org.danieh.tmdb.domain

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.danieh.tmdb.domain.model.anyMovie
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

class InMemoryMovieLocalDataSourceTest {

    private val databaseScopeFake = DatabaseScopeFake()
    private val dataSource = databaseScopeFake.movieLocalDataSource

    @Test
    fun `re-inserting movies updates them instead of adding duplicates`() = runTest {
        dataSource.insertPopularMovies(
            listOf(anyMovie(id = 1, title = "Old"), anyMovie(id = 2)), startRank = 0, resetRanking = true
        )

        dataSource.insertPopularMovies(
            listOf(anyMovie(id = 1, title = "New"), anyMovie(id = 3)), startRank = 20, resetRanking = false
        )

        val movies = dataSource.getPopularMovies().first()
        assertEquals(listOf(2, 1, 3), movies.map { it.id })
        assertEquals("New", movies.first { it.id == 1 }.title)
    }

    @Test
    fun `re-inserting a saved movie keeps its watch later state and note`() = runTest {
        dataSource.insertMovies(listOf(anyMovie(id = 1)))
        dataSource.setWatchLater(id = 1, isWatchLater = true)
        dataSource.setWatchLaterNote(id = 1, note = "wait for the sequel")

        dataSource.insertMovies(listOf(anyMovie(id = 1)))

        val movie = dataSource.getMovieById(1).first()
        assertEquals(true, movie?.isWatchLater)
        assertEquals("wait for the sequel", movie?.watchLaterNote)
    }

    @Test
    fun `watch later movies are listed in the order they were added`() = runTest {
        dataSource.insertMovies(listOf(anyMovie(id = 1), anyMovie(id = 2), anyMovie(id = 3)))

        dataSource.setWatchLater(id = 3, isWatchLater = true)
        dataSource.setWatchLater(id = 1, isWatchLater = true)
        dataSource.setWatchLater(id = 2, isWatchLater = true)

        assertEquals(listOf(3, 1, 2), dataSource.getWatchLaterMovies().first().map { it.id })
    }

    @Test
    fun `adding an already saved movie keeps its position and note`() = runTest {
        dataSource.insertMovies(listOf(anyMovie(id = 1), anyMovie(id = 2)))
        dataSource.setWatchLater(id = 1, isWatchLater = true)
        dataSource.setWatchLater(id = 2, isWatchLater = true)
        dataSource.setWatchLaterNote(id = 1, note = "first")

        dataSource.setWatchLater(id = 1, isWatchLater = true)

        val watchLater = dataSource.getWatchLaterMovies().first()
        assertEquals(listOf(1, 2), watchLater.map { it.id })
        assertEquals("first", watchLater.first().watchLaterNote)
    }

    @Test
    fun `popular movies are ordered by rank and not by insertion order`() = runTest {
        dataSource.insertPopularMovies(listOf(anyMovie(id = 3), anyMovie(id = 4)), startRank = 20, resetRanking = false)
        dataSource.insertPopularMovies(listOf(anyMovie(id = 1), anyMovie(id = 2)), startRank = 0, resetRanking = false)

        assertEquals(listOf(1, 2, 3, 4), dataSource.getPopularMovies().first().map { it.id })
    }

    @Test
    fun `resetting the ranking hides movies that are not in the new page`() = runTest {
        dataSource.insertPopularMovies(listOf(anyMovie(id = 1), anyMovie(id = 2)), startRank = 0, resetRanking = true)
        dataSource.insertPopularMovies(listOf(anyMovie(id = 3)), startRank = 20, resetRanking = false)

        dataSource.insertPopularMovies(listOf(anyMovie(id = 2), anyMovie(id = 4)), startRank = 0, resetRanking = true)

        assertEquals(listOf(2, 4), dataSource.getPopularMovies().first().map { it.id })
    }

    @Test
    fun `a movie inserted again keeps a single position at its latest rank`() = runTest {
        dataSource.insertPopularMovies(listOf(anyMovie(id = 1), anyMovie(id = 2)), startRank = 0, resetRanking = true)

        dataSource.insertPopularMovies(listOf(anyMovie(id = 1), anyMovie(id = 3)), startRank = 20, resetRanking = false)

        assertEquals(listOf(2, 1, 3), dataSource.getPopularMovies().first().map { it.id })
    }

    @Test
    fun `resetting the ranking keeps watch later and notes of movies that drop out`() = runTest {
        dataSource.insertPopularMovies(listOf(anyMovie(id = 1)), startRank = 0, resetRanking = true)
        dataSource.setWatchLater(id = 1, isWatchLater = true)
        dataSource.setWatchLaterNote(id = 1, note = "weekend")

        dataSource.insertPopularMovies(listOf(anyMovie(id = 2)), startRank = 0, resetRanking = true)

        assertEquals(listOf(2), dataSource.getPopularMovies().first().map { it.id })
        val watchLater = dataSource.getWatchLaterMovies().first()
        assertEquals(listOf(1), watchLater.map { it.id })
        assertEquals("weekend", watchLater.single().watchLaterNote)
    }

    @AfterTest
    fun after() = runTest { databaseScopeFake.cleanUpMovies() }
}
