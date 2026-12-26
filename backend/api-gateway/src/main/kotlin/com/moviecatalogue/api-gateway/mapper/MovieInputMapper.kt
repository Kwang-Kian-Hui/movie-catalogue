package com.moviecatalogue.api_gateway.mapper

import com.moviecatalogue.api_gateway.model.MovieInputDto
import com.moviecatalogue.catalogue.v1.CreateMovieRequest
import com.moviecatalogue.catalogue.v1.UpdateMovieRequest

fun MovieInputDto.toCreateRequest(): CreateMovieRequest {
    val builder = CreateMovieRequest.newBuilder()
        .setTitle(title)
        .setStatus(status.toProto())
        .addAllGenreIds(genreIds)

    description?.let { builder.setDescription(it) }
    duration?.let { builder.setDuration(it) }
    releaseDate?.let { builder.setReleaseDate(it) }
    movieArtId?.let { builder.setMovieArtId(it) }

    return builder.build()
}

fun MovieInputDto.toUpdateRequest(id: String): UpdateMovieRequest {
    val builder = UpdateMovieRequest.newBuilder()
        .setId(id)
        .setTitle(title)
        .setStatus(status.toProto())
        .addAllGenreIds(genreIds)

    description?.let { builder.setDescription(it) }
    duration?.let { builder.setDuration(it) }
    releaseDate?.let { builder.setReleaseDate(it) }
    movieArtId?.let { builder.setMovieArtId(it) }

    return builder.build()
}