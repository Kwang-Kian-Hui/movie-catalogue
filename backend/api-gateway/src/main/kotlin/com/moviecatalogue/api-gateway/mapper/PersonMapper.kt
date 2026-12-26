package com.moviecatalogue.api_gateway.mapper

import com.moviecatalogue.api_gateway.model.MovieCreditDto
import com.moviecatalogue.api_gateway.model.MovieCreditRole
import com.moviecatalogue.api_gateway.model.MovieCreditRecordDto
import com.moviecatalogue.api_gateway.model.PersonCreditDto
import com.moviecatalogue.api_gateway.model.PersonDto
import com.moviecatalogue.api_gateway.model.PersonPageDto
import com.moviecatalogue.catalogue.v1.ListPeopleResponse
import com.moviecatalogue.catalogue.v1.MovieCredit as MovieCreditProto
import com.moviecatalogue.catalogue.v1.MovieCreditRole as MovieCreditRoleProto
import com.moviecatalogue.catalogue.v1.Person as PersonProto

fun PersonProto.toDto() = PersonDto(
    id = id,
    name = name,
    birthDate = if (hasBirthDate()) birthDate else null,
    description = if (hasDescription()) description else null,
)

fun ListPeopleResponse.toDto() = PersonPageDto(
    items = peopleList.map { it.toDto() },
    pageInfo = pageInfo.toDto(),
)

fun MovieCreditProto.toMovieCreditDto() = MovieCreditDto(
    id = id,
    role = role.toModel(),
    characterName = if (hasCharacterName()) characterName else null,
    person = person.toDto(),
)

fun MovieCreditProto.toPersonCreditDto() = PersonCreditDto(
    id = id,
    role = role.toModel(),
    characterName = if (hasCharacterName()) characterName else null,
    movie = movie.toDto(),
)

fun MovieCreditRoleProto.toModel(): MovieCreditRole = when (this) {
    MovieCreditRoleProto.MOVIE_CREDIT_ROLE_ACTOR -> MovieCreditRole.ACTOR
    MovieCreditRoleProto.MOVIE_CREDIT_ROLE_DIRECTOR -> MovieCreditRole.DIRECTOR
    MovieCreditRoleProto.MOVIE_CREDIT_ROLE_WRITER -> MovieCreditRole.WRITER
    MovieCreditRoleProto.MOVIE_CREDIT_ROLE_PRODUCER -> MovieCreditRole.PRODUCER
    else -> error("unexpected credit role from catalogue: $this")
}

fun MovieCreditRole.toProto(): MovieCreditRoleProto = when (this) {
    MovieCreditRole.ACTOR -> MovieCreditRoleProto.MOVIE_CREDIT_ROLE_ACTOR
    MovieCreditRole.DIRECTOR -> MovieCreditRoleProto.MOVIE_CREDIT_ROLE_DIRECTOR
    MovieCreditRole.WRITER -> MovieCreditRoleProto.MOVIE_CREDIT_ROLE_WRITER
    MovieCreditRole.PRODUCER -> MovieCreditRoleProto.MOVIE_CREDIT_ROLE_PRODUCER
}

fun MovieCreditProto.toRecordDto() = MovieCreditRecordDto(
    id = id,
    movieId = movieId,
    personId = personId,
    role = role.toModel(),
    characterName = if (hasCharacterName()) characterName else null,
)