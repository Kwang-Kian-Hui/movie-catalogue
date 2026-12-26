package com.moviecatalogue.api_gateway.model

data class MovieArtUploadDto(
    val movieArtId: String,
    val uploadUrl: String,
    val expiresInSeconds: Int,
)