package com.moviecatalogue.catalogue_service.grpc

import com.google.protobuf.Timestamp
import com.moviecatalogue.catalogue.v1.Genre as GenreProto
import com.moviecatalogue.catalogue.v1.Movie as MovieProto
import com.moviecatalogue.catalogue.v1.MovieStatus as MovieStatusProto
import com.moviecatalogue.catalogue_service.entity.Genre
import com.moviecatalogue.catalogue_service.entity.Movie
import com.moviecatalogue.catalogue_service.entity.MovieStatus
import com.moviecatalogue.catalogue_service.exception.InvalidInputException
import java.time.Instant

fun Genre.toProto(): GenreProto =
    GenreProto.newBuilder()
        .setId(requireNotNull(id).toString())
        .setName(name)
        .build()

fun Movie.toProto(): MovieProto {
    val builder = MovieProto.newBuilder()
        .setId(requireNotNull(id).toString())
        .setTitle(title)
        .setStatus(status.toProto())
        .addAllGenres(genres.sortedBy { it.name }.map { it.toProto() })
        .setCreatedAt(createdAt.toTimestamp())
        .setUpdatedAt(updatedAt.toTimestamp())

    // proto3 optional fields: only set them when there is a value
    description?.let { builder.setDescription(it) }
    duration?.let { builder.setDuration(it) }
    movieArtId?.let { builder.setMovieArtId(it.toString()) }
    releaseDate?.let { builder.setReleaseDate(it.toString()) }
    return builder.build()
}

fun MovieStatusProto.toDomain(): MovieStatus = when (this) {
    MovieStatusProto.MOVIE_STATUS_COMING_SOON -> MovieStatus.COMING_SOON
    MovieStatusProto.MOVIE_STATUS_AIRING -> MovieStatus.AIRING
    MovieStatusProto.MOVIE_STATUS_CANCELLED -> MovieStatus.CANCELLED
    MovieStatusProto.MOVIE_STATUS_ENDED -> MovieStatus.ENDED
    MovieStatusProto.MOVIE_STATUS_UNSPECIFIED,
    MovieStatusProto.UNRECOGNIZED,
    -> throw InvalidInputException("status must be specified")
}

fun MovieStatus.toProto(): MovieStatusProto = when (this) {
    MovieStatus.COMING_SOON -> MovieStatusProto.MOVIE_STATUS_COMING_SOON
    MovieStatus.AIRING -> MovieStatusProto.MOVIE_STATUS_AIRING
    MovieStatus.CANCELLED -> MovieStatusProto.MOVIE_STATUS_CANCELLED
    MovieStatus.ENDED -> MovieStatusProto.MOVIE_STATUS_ENDED
}

private fun Instant.toTimestamp(): Timestamp =
    Timestamp.newBuilder().setSeconds(epochSecond).setNanos(nano).build()