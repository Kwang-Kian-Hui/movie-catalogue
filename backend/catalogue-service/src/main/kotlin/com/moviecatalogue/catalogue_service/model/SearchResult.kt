package com.moviecatalogue.catalogue_service.model

import com.moviecatalogue.catalogue_service.entity.Movie
import com.moviecatalogue.catalogue_service.entity.Person

data class SearchResult(
    val movies: List<Movie>,
    val people: List<Person>,
)