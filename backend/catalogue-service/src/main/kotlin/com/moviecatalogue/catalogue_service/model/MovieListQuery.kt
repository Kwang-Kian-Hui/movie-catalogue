package com.moviecatalogue.catalogue_service.model

import com.moviecatalogue.catalogue_service.entity.MovieStatus

enum class MovieSortField { RELEASE_DATE, TITLE, CREATED_AT }

enum class SortDirection { ASC, DESC }

data class MovieListQuery(
    val page: Int,
    val size: Int,
    val sortField: MovieSortField,
    val sortDirection: SortDirection,
    val genreId: String?,
    val status: MovieStatus?,
)