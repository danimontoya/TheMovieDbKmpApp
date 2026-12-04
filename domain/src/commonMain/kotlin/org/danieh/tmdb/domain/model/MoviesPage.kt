package org.danieh.tmdb.domain.model

/** One page of TMDB popular movies, each with its genre ids. */
data class MoviesPage(
    val page: Int,
    val totalPages: Int,
    val movies: List<Pair<Movie, List<Int>>>
) {
    val hasMore: Boolean get() = page < totalPages

    companion object {
        /** TMDB returns 20 results per page; used to compute the global rank of each movie. */
        const val PAGE_SIZE = 20
    }
}
