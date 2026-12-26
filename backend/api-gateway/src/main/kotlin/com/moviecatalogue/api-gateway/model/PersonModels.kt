package com.moviecatalogue.api_gateway.model

enum class MovieCreditRole { ACTOR, DIRECTOR, WRITER, PRODUCER }

data class PersonDto(
    val id: String,
    val name: String,
    val birthDate: String?,
    val description: String?,
)

data class PersonPageDto(
    val items: List<PersonDto>,
    val pageInfo: PageInfoDto,
)

data class MovieCreditDto(
    val id: String,
    val role: MovieCreditRole,
    val characterName: String?,
    val person: PersonDto,
)

data class PersonCreditDto(
    val id: String,
    val role: MovieCreditRole,
    val characterName: String?,
    val movie: MovieDto,
)

data class PersonInputDto(
    val name: String,
    val birthDate: String?,
    val description: String?,
)

data class MovieCreditRecordDto(
    val id: String,
    val movieId: String,
    val personId: String,
    val role: MovieCreditRole,
    val characterName: String?,
)