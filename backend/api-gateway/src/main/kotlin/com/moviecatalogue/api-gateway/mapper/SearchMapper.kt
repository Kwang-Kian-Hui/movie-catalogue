package com.moviecatalogue.api_gateway.mapper

import com.moviecatalogue.api_gateway.model.SearchResultDto
import com.moviecatalogue.catalogue.v1.SearchResponse

fun SearchResponse.toDto() = SearchResultDto(
    movies = moviesList.map { it.toDto() },
    people = peopleList.map { it.toDto() },
)