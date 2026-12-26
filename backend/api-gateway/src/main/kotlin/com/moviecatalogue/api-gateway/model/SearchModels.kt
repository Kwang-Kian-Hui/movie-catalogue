package com.moviecatalogue.api_gateway.model

data class SearchResultDto(
    val movies: List<MovieDto>,
    val people: List<PersonDto>,
)