package com.moviecatalogue.api_gateway.model

enum class MovieStatus { COMING_SOON, AIRING, CANCELLED, ENDED }

enum class MovieSortField { RELEASE_DATE, TITLE, CREATED_AT }

enum class SortDirection { ASC, DESC }

data class GenreDto(
    val id: String,
    val name: String,
)

data class MovieDto(
    val id: String,
    val title: String,
    val description: String?,
    val status: MovieStatus,
    val duration: Int?,
    val releaseDate: String?,
    val movieArtId: String?,
    val genres: List<GenreDto>,
    val createdAt: String,
    val updatedAt: String,
)

data class PageInfoDto(
    val page: Int,
    val size: Int,
    val totalItems: Long,
    val totalPages: Int,
)

data class MoviePageDto(
    val items: List<MovieDto>,
    val pageInfo: PageInfoDto,
)

data class MovieInputDto(
    val title: String,
    val description: String?,
    val status: MovieStatus,
    val duration: Int?,
    val releaseDate: String?,
    val movieArtId: String?,
    val genreIds: List<String>,
)