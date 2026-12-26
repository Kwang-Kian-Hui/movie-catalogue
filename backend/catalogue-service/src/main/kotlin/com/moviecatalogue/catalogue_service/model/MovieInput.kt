package com.moviecatalogue.catalogue_service.model

import com.moviecatalogue.catalogue_service.entity.MovieStatus

data class MovieInput(
    val title: String,
    val description: String?,
    val status: MovieStatus,
    val duration: Int?,
    val movieArtId: String?,
    val releaseDate: String?,
    val genreIds: List<String>,
)