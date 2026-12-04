package org.danieh.tmdb.domain

import arrow.core.Either
import arrow.core.left
import arrow.core.right
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.danieh.tmdb.domain.model.MoviesPage
import org.danieh.tmdb.domain.model.anyMovie
import org.danieh.tmdb.domain.scope.NetworkScope
import org.danieh.tmdb.domain.usecase.keepFirstPopularPageUseCase
import org.danieh.tmdb.domain.usecase.syncMoviesUseCase
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

class SyncMoviesUseCaseTest {

    private val databaseScopeFake = DatabaseScopeFake()

    /** Serves the given pages and records which ones were requested. */
    private class PagedNetworkServiceFake(private val pages: Map<Int, List<Int>>, private val totalPages: Int) :
        NetworkServiceFake() {
        val requestedPages = mutableListOf<Int>()

        override suspend fun getPopularMovies(page: Int): Either<NetworkError, MoviesPage> {
            requestedPages += page
            return MoviesPage(
                page = page,
                totalPages = totalPages,
                movies = pages.getValue(page).map { id -> anyMovie(id = id) to listOf(28) }
            ).right()
        }
    }

    private suspend fun sync(networkService: NetworkService, page: Int) =
        context(NetworkScope(networkService), databaseScopeFake) { syncMoviesUseCase(page) }

    private suspend fun popularIds() = databaseScopeFake.movieLocalDataSource.getPopularMovies().first().map { it.id }

    @Test
    fun `sync page 1 stores the movies in TMDB order and returns the page`() = runTest {
        val networkService = PagedNetworkServiceFake(pages = mapOf(1 to listOf(3, 1, 2)), totalPages = 5)

        val result = sync(networkService, page = 1)

        assertEquals(listOf(1), networkService.requestedPages)
        assertEquals(1, result.getOrNull()?.page)
        assertEquals(true, result.getOrNull()?.hasMore)
        assertEquals(listOf(3, 1, 2), popularIds())
        assertEquals(listOf(28), databaseScopeFake.movieGenreCrossRefLocalDataSource.getGenreIdsByMovie(3))
    }

    @Test
    fun `sync page N appends its movies after the previous pages`() = runTest {
        val networkService = PagedNetworkServiceFake(
            pages = mapOf(1 to listOf(10, 11), 2 to listOf(5, 6)),
            totalPages = 2
        )

        sync(networkService, page = 1)
        val result = sync(networkService, page = 2)

        assertEquals(false, result.getOrNull()?.hasMore)
        assertEquals(listOf(10, 11, 5, 6), popularIds())
    }

    @Test
    fun `sync page 1 again restarts the ranking`() = runTest {
        var firstPage = listOf(1, 2)
        val networkService = object : NetworkServiceFake() {
            override suspend fun getPopularMovies(page: Int): Either<NetworkError, MoviesPage> =
                MoviesPage(
                    page = page,
                    totalPages = 10,
                    movies = (if (page == 1) firstPage else listOf(3)).map { anyMovie(id = it) to emptyList() }
                ).right()
        }
        sync(networkService, page = 1)
        sync(networkService, page = 2)
        databaseScopeFake.movieLocalDataSource.setWatchLater(id = 3, isWatchLater = true)
        databaseScopeFake.movieLocalDataSource.setWatchLaterNote(id = 3, note = "keep me")

        firstPage = listOf(2, 4)
        sync(networkService, page = 1)

        assertEquals(listOf(2, 4), popularIds())
        val watchLater = databaseScopeFake.movieLocalDataSource.getWatchLaterMovies().first().single()
        assertEquals(3, watchLater.id)
        assertEquals("keep me", watchLater.watchLaterNote)
    }

    @Test
    fun `a movie repeated across pages is shown once`() = runTest {
        val networkService = PagedNetworkServiceFake(
            pages = mapOf(1 to listOf(1, 2, 3), 2 to listOf(3, 4)),
            totalPages = 2
        )

        sync(networkService, page = 1)
        sync(networkService, page = 2)

        assertEquals(listOf(1, 2, 3, 4), popularIds())
    }

    @Test
    fun `a movie repeated within a page is stored once at its first position`() = runTest {
        val networkService = PagedNetworkServiceFake(pages = mapOf(1 to listOf(1, 2, 1, 3)), totalPages = 1)

        sync(networkService, page = 1)

        assertEquals(listOf(1, 2, 3), popularIds())
    }

    @Test
    fun `keeping the first page hides the pages of a previous session`() = runTest {
        val networkService = PagedNetworkServiceFake(
            pages = mapOf(1 to listOf(1, 2), 2 to listOf(3, 4)),
            totalPages = 2
        )
        sync(networkService, page = 1)
        sync(networkService, page = 2)

        val result = context(databaseScopeFake) { keepFirstPopularPageUseCase() }

        assertEquals(Unit.right(), result)
        assertEquals(listOf(1, 2), popularIds())
    }

    @Test
    fun `sync movies failure stores nothing`() = runTest {
        val networkService = object : NetworkServiceFake() {
            override suspend fun getPopularMovies(page: Int): Either<NetworkError, MoviesPage> =
                NetworkError.UnknownError.left()
        }

        val result = sync(networkService, page = 1)

        assertEquals(NetworkError.UnknownError.left(), result)
        assertEquals(emptyList(), popularIds())
    }

    @AfterTest
    fun after() = runTest { databaseScopeFake.cleanUpMovies() }
}
