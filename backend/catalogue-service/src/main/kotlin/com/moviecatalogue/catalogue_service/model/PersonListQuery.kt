package com.moviecatalogue.catalogue_service.model

import com.moviecatalogue.catalogue_service.entity.MovieCreditRole

data class PersonListQuery(
    val page: Int,
    val size: Int,
    val role: MovieCreditRole?,
)