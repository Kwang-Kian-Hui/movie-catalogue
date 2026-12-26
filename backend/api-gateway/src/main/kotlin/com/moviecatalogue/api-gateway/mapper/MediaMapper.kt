package com.moviecatalogue.api_gateway.mapper

import com.moviecatalogue.api_gateway.model.MovieArtUploadDto
import com.moviecatalogue.media.v1.CreateMovieArtUploadUrlResponse

fun CreateMovieArtUploadUrlResponse.toDto() = MovieArtUploadDto(
    movieArtId = movieArtId,
    uploadUrl = uploadUrl,
    expiresInSeconds = expiresInSeconds.toInt(),
)