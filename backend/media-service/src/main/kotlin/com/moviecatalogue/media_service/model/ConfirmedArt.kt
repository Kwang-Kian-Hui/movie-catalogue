package com.moviecatalogue.media_service.model

data class ConfirmedArt(
    val movieArtId: String,
    val contentType: String,
    val sizeBytes: Long,
)