package com.moviecatalogue.catalogue_service.model

import com.moviecatalogue.catalogue_service.entity.MovieCreditRole

data class MovieCreditInput(
    val movieId: String,
    val personId: String,
    val role: MovieCreditRole,
    val characterName: String?,
)