package com.moviecatalogue.catalogue_service.grpc

import com.google.protobuf.Timestamp
import com.moviecatalogue.catalogue.v1.AddMovieCreditRequest
import com.moviecatalogue.catalogue.v1.CreateMovieRequest
import com.moviecatalogue.catalogue.v1.CreatePersonRequest
import com.moviecatalogue.catalogue.v1.UpdateMovieRequest
import com.moviecatalogue.catalogue.v1.UpdatePersonRequest
import com.moviecatalogue.catalogue.v1.Genre as GenreProto
import com.moviecatalogue.catalogue.v1.Movie as MovieProto
import com.moviecatalogue.catalogue.v1.MovieCredit as MovieCreditProto
import com.moviecatalogue.catalogue.v1.MovieCreditRole as MovieCreditRoleProto
import com.moviecatalogue.catalogue.v1.MovieStatus as MovieStatusProto
import com.moviecatalogue.catalogue.v1.MovieSortField as MovieSortFieldProto
import com.moviecatalogue.catalogue.v1.PageInfo
import com.moviecatalogue.catalogue.v1.Person as PersonProto
import com.moviecatalogue.catalogue.v1.SortDirection as SortDirectionProto
import com.moviecatalogue.catalogue_service.entity.Genre
import com.moviecatalogue.catalogue_service.entity.Movie
import com.moviecatalogue.catalogue_service.entity.MovieCredit
import com.moviecatalogue.catalogue_service.entity.MovieCreditRole
import com.moviecatalogue.catalogue_service.entity.MovieStatus
import com.moviecatalogue.catalogue_service.entity.Person
import com.moviecatalogue.catalogue_service.exception.InvalidInputException
import com.moviecatalogue.catalogue_service.model.MovieCreditInput
import com.moviecatalogue.catalogue_service.model.MovieInput
import com.moviecatalogue.catalogue_service.model.MovieSortField
import com.moviecatalogue.catalogue_service.model.PageResult
import com.moviecatalogue.catalogue_service.model.PersonInput
import com.moviecatalogue.catalogue_service.model.SortDirection
import java.time.Instant

fun Genre.toProto(): GenreProto =
    GenreProto.newBuilder()
        .setId(requireNotNull(id).toString())
        .setName(name)
        .build()

fun Movie.toProto(): MovieProto {
    val builder = MovieProto.newBuilder()
        .setId(requireNotNull(id).toString())
        .setTitle(title)
        .setStatus(status.toProto())
        .addAllGenres(genres.sortedBy { it.name }.map { it.toProto() })
        .setCreatedAt(createdAt.toTimestamp())
        .setUpdatedAt(updatedAt.toTimestamp())

    description?.let { builder.setDescription(it) }
    duration?.let { builder.setDuration(it) }
    movieArtId?.let { builder.setMovieArtId(it.toString()) }
    releaseDate?.let { builder.setReleaseDate(it.toString()) }
    return builder.build()
}

fun MovieStatusProto.toDomain(): MovieStatus = when (this) {
    MovieStatusProto.MOVIE_STATUS_COMING_SOON -> MovieStatus.COMING_SOON
    MovieStatusProto.MOVIE_STATUS_AIRING -> MovieStatus.AIRING
    MovieStatusProto.MOVIE_STATUS_CANCELLED -> MovieStatus.CANCELLED
    MovieStatusProto.MOVIE_STATUS_ENDED -> MovieStatus.ENDED
    MovieStatusProto.MOVIE_STATUS_UNSPECIFIED,
    MovieStatusProto.UNRECOGNIZED,
        -> throw InvalidInputException("status must be specified")
}

fun MovieStatus.toProto(): MovieStatusProto = when (this) {
    MovieStatus.COMING_SOON -> MovieStatusProto.MOVIE_STATUS_COMING_SOON
    MovieStatus.AIRING -> MovieStatusProto.MOVIE_STATUS_AIRING
    MovieStatus.CANCELLED -> MovieStatusProto.MOVIE_STATUS_CANCELLED
    MovieStatus.ENDED -> MovieStatusProto.MOVIE_STATUS_ENDED
}

fun MovieSortFieldProto.toDomain(): MovieSortField = when (this) {
    MovieSortFieldProto.MOVIE_SORT_FIELD_RELEASE_DATE -> MovieSortField.RELEASE_DATE
    MovieSortFieldProto.MOVIE_SORT_FIELD_TITLE -> MovieSortField.TITLE
    MovieSortFieldProto.MOVIE_SORT_FIELD_CREATED_AT -> MovieSortField.CREATED_AT
    MovieSortFieldProto.UNRECOGNIZED -> throw InvalidInputException("unknown sort field")
}

fun SortDirectionProto.toDomain(): SortDirection = when (this) {
    SortDirectionProto.SORT_DIRECTION_ASC -> SortDirection.ASC
    SortDirectionProto.SORT_DIRECTION_DESC -> SortDirection.DESC
    SortDirectionProto.UNRECOGNIZED -> throw InvalidInputException("unknown sort direction")
}

fun <T> PageResult<T>.toPageInfo(): PageInfo =
    PageInfo.newBuilder()
        .setPage(page)
        .setSize(size)
        .setTotalItems(totalItems)
        .setTotalPages(totalPages)
        .build()

fun CreateMovieRequest.toInput() = MovieInput(
    title = title,
    description = if (hasDescription()) description else null,
    status = status.toDomain(),
    duration = if (hasDuration()) duration else null,
    movieArtId = if (hasMovieArtId()) movieArtId else null,
    releaseDate = if (hasReleaseDate()) releaseDate else null,
    genreIds = genreIdsList,
)

fun UpdateMovieRequest.toInput() = MovieInput(
    title = title,
    description = if (hasDescription()) description else null,
    status = status.toDomain(),
    duration = if (hasDuration()) duration else null,
    movieArtId = if (hasMovieArtId()) movieArtId else null,
    releaseDate = if (hasReleaseDate()) releaseDate else null,
    genreIds = genreIdsList,
)

fun Person.toProto(): PersonProto {
    val builder = PersonProto.newBuilder()
        .setId(requireNotNull(id).toString())
        .setName(name)
    description?.let { builder.setDescription(it) }
    birthDate?.let { builder.setBirthDate(it.toString()) }
    return builder.build()
}

fun CreatePersonRequest.toInput() = PersonInput(
    name = name,
    description = if (hasDescription()) description else null,
    birthDate = if (hasBirthDate()) birthDate else null,
)

fun MovieCreditRoleProto.toDomain(): MovieCreditRole = when (this) {
    MovieCreditRoleProto.MOVIE_CREDIT_ROLE_ACTOR -> MovieCreditRole.ACTOR
    MovieCreditRoleProto.MOVIE_CREDIT_ROLE_DIRECTOR -> MovieCreditRole.DIRECTOR
    MovieCreditRoleProto.MOVIE_CREDIT_ROLE_WRITER -> MovieCreditRole.WRITER
    MovieCreditRoleProto.MOVIE_CREDIT_ROLE_PRODUCER -> MovieCreditRole.PRODUCER
    MovieCreditRoleProto.MOVIE_CREDIT_ROLE_UNSPECIFIED,
    MovieCreditRoleProto.UNRECOGNIZED,
        -> throw InvalidInputException("role must be specified")
}

fun UpdatePersonRequest.toInput() = PersonInput(
    name = name,
    description = if (hasDescription()) description else null,
    birthDate = if (hasBirthDate()) birthDate else null,
)

fun MovieCreditRole.toProto(): MovieCreditRoleProto = when (this) {
    MovieCreditRole.ACTOR -> MovieCreditRoleProto.MOVIE_CREDIT_ROLE_ACTOR
    MovieCreditRole.DIRECTOR -> MovieCreditRoleProto.MOVIE_CREDIT_ROLE_DIRECTOR
    MovieCreditRole.WRITER -> MovieCreditRoleProto.MOVIE_CREDIT_ROLE_WRITER
    MovieCreditRole.PRODUCER -> MovieCreditRoleProto.MOVIE_CREDIT_ROLE_PRODUCER
}

fun MovieCredit.toProto(withMovie: Boolean = false, withPerson: Boolean = false): MovieCreditProto {
    val builder = MovieCreditProto.newBuilder()
        .setId(requireNotNull(id).toString())
        .setMovieId(requireNotNull(movie.id).toString())
        .setPersonId(requireNotNull(person.id).toString())
        .setRole(role.toProto())

    characterName?.let { builder.setCharacterName(it) }
    if (withMovie) builder.setMovie(movie.toProto())
    if (withPerson) builder.setPerson(person.toProto())
    return builder.build()
}

fun AddMovieCreditRequest.toInput() = MovieCreditInput(
    movieId = movieId,
    personId = personId,
    role = role.toDomain(),
    characterName = if (hasCharacterName()) characterName else null,
)

private fun Instant.toTimestamp(): Timestamp =
    Timestamp.newBuilder().setSeconds(epochSecond).setNanos(nano).build()