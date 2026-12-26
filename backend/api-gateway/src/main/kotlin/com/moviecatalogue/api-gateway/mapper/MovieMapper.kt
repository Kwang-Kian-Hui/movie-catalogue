package com.moviecatalogue.api_gateway.mapper

import com.google.protobuf.Timestamp
import com.moviecatalogue.api_gateway.model.GenreDto
import com.moviecatalogue.api_gateway.model.MovieDto
import com.moviecatalogue.api_gateway.model.MovieSortField
import com.moviecatalogue.api_gateway.model.MoviePageDto
import com.moviecatalogue.api_gateway.model.MovieStatus
import com.moviecatalogue.api_gateway.model.PageInfoDto
import com.moviecatalogue.api_gateway.model.SortDirection
import com.moviecatalogue.catalogue.v1.Genre as GenreProto
import com.moviecatalogue.catalogue.v1.ListMoviesResponse
import com.moviecatalogue.catalogue.v1.Movie as MovieProto
import com.moviecatalogue.catalogue.v1.MovieSortField as MovieSortFieldProto
import com.moviecatalogue.catalogue.v1.MovieStatus as MovieStatusProto
import com.moviecatalogue.catalogue.v1.PageInfo as PageInfoProto
import com.moviecatalogue.catalogue.v1.SortDirection as SortDirectionProto
import java.time.Instant

fun GenreProto.toDto() = GenreDto(id = id, name = name)

fun MovieProto.toDto() = MovieDto(
    id = id,
    title = title,
    description = if (hasDescription()) description else null,
    status = status.toModel(),
    duration = if (hasDuration()) duration else null,
    releaseDate = if (hasReleaseDate()) releaseDate else null,
    movieArtId = if (hasMovieArtId()) movieArtId else null,
    genres = genresList.map { it.toDto() },
    createdAt = createdAt.toIsoString(),
    updatedAt = updatedAt.toIsoString(),
)

fun PageInfoProto.toDto() = PageInfoDto(
    page = page.toInt(),
    size = size.toInt(),
    totalItems = totalItems.toLong(),
    totalPages = totalPages.toInt(),
)

fun ListMoviesResponse.toDto() = MoviePageDto(
    items = moviesList.map { it.toDto() },
    pageInfo = pageInfo.toDto(),
)

fun MovieStatusProto.toModel(): MovieStatus = when (this) {
    MovieStatusProto.MOVIE_STATUS_COMING_SOON -> MovieStatus.COMING_SOON
    MovieStatusProto.MOVIE_STATUS_AIRING -> MovieStatus.AIRING
    MovieStatusProto.MOVIE_STATUS_CANCELLED -> MovieStatus.CANCELLED
    MovieStatusProto.MOVIE_STATUS_ENDED -> MovieStatus.ENDED
    else -> error("unexpected movie status from catalogue: $this")
}

fun MovieStatus.toProto(): MovieStatusProto = when (this) {
    MovieStatus.COMING_SOON -> MovieStatusProto.MOVIE_STATUS_COMING_SOON
    MovieStatus.AIRING -> MovieStatusProto.MOVIE_STATUS_AIRING
    MovieStatus.CANCELLED -> MovieStatusProto.MOVIE_STATUS_CANCELLED
    MovieStatus.ENDED -> MovieStatusProto.MOVIE_STATUS_ENDED
}

fun MovieSortField.toProto(): MovieSortFieldProto = when (this) {
    MovieSortField.RELEASE_DATE -> MovieSortFieldProto.MOVIE_SORT_FIELD_RELEASE_DATE
    MovieSortField.TITLE -> MovieSortFieldProto.MOVIE_SORT_FIELD_TITLE
    MovieSortField.CREATED_AT -> MovieSortFieldProto.MOVIE_SORT_FIELD_CREATED_AT
}

fun SortDirection.toProto(): SortDirectionProto = when (this) {
    SortDirection.ASC -> SortDirectionProto.SORT_DIRECTION_ASC
    SortDirection.DESC -> SortDirectionProto.SORT_DIRECTION_DESC
}

private fun Timestamp.toIsoString(): String =
    Instant.ofEpochSecond(seconds, nanos.toLong()).toString()