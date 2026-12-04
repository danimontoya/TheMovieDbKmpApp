package org.danieh.tmdb.domain.model

data class MoviesPage(
    val page: Int,
    val totalPages: Int,
    val movies: List<Pair<Movie, List<Int>>>
) {
    val hasMore: Boolean get() = page < totalPages

    companion object {
        const val PAGE_SIZE = 20
    }
}
