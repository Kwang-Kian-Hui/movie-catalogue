package com.moviecatalogue.api_gateway.controller

import com.moviecatalogue.api_gateway.mapper.toMovieCreditDto
import com.moviecatalogue.api_gateway.mapper.toPersonCreditDto
import com.moviecatalogue.api_gateway.mapper.toRecordDto
import com.moviecatalogue.api_gateway.mapper.toProto
import com.moviecatalogue.api_gateway.model.MovieCreditDto
import com.moviecatalogue.api_gateway.model.MovieCreditRole
import com.moviecatalogue.api_gateway.model.MovieCreditRecordDto
import com.moviecatalogue.api_gateway.model.MovieDto
import com.moviecatalogue.api_gateway.model.PersonCreditDto
import com.moviecatalogue.api_gateway.model.PersonDto
import com.moviecatalogue.catalogue.v1.AddMovieCreditRequest
import com.moviecatalogue.catalogue.v1.DeleteMovieCreditRequest
import com.moviecatalogue.catalogue.v1.ListMovieCreditsRequest
import com.moviecatalogue.catalogue.v1.ListPersonCreditsRequest
import com.moviecatalogue.catalogue.v1.MovieCreditServiceGrpc
import com.moviecatalogue.catalogue.v1.UpdateMovieCreditRequest
import org.springframework.graphql.data.method.annotation.Argument
import org.springframework.graphql.data.method.annotation.MutationMapping
import org.springframework.graphql.data.method.annotation.SchemaMapping
import org.springframework.stereotype.Controller

@Controller
class CreditController(
    private val creditStub: MovieCreditServiceGrpc.MovieCreditServiceBlockingStub,
) {
    @SchemaMapping(typeName = "Movie", field = "credits")
    fun movieCredits(movie: MovieDto, @Argument role: MovieCreditRole?): List<MovieCreditDto> {
        val request = ListMovieCreditsRequest.newBuilder().setMovieId(movie.id)
        role?.let { request.setRole(it.toProto()) }

        return creditStub.listMovieCredits(request.build())
            .creditsList
            .map { it.toMovieCreditDto() }
    }

    @SchemaMapping(typeName = "Person", field = "credits")
    fun personCredits(person: PersonDto): List<PersonCreditDto> =
        creditStub.listPersonCredits(ListPersonCreditsRequest.newBuilder().setPersonId(person.id).build())
            .creditsList
            .map { it.toPersonCreditDto() }

    @MutationMapping
    fun addMovieCredit(
        @Argument movieId: String,
        @Argument personId: String,
        @Argument role: MovieCreditRole,
        @Argument characterName: String?,
    ): MovieCreditRecordDto {
        val request = AddMovieCreditRequest.newBuilder()
            .setMovieId(movieId)
            .setPersonId(personId)
            .setRole(role.toProto())

        characterName?.let { request.setCharacterName(it) }

        return creditStub.addMovieCredit(request.build()).credit.toRecordDto()
    }

    @MutationMapping
    fun updateMovieCredit(
        @Argument id: String,
        @Argument role: MovieCreditRole,
        @Argument characterName: String?,
    ): MovieCreditRecordDto {
        val request = UpdateMovieCreditRequest.newBuilder()
            .setId(id)
            .setRole(role.toProto())

        characterName?.let { request.setCharacterName(it) }

        return creditStub.updateMovieCredit(request.build()).credit.toRecordDto()
    }

    @MutationMapping
    fun deleteMovieCredit(@Argument id: String): String {
        creditStub.deleteMovieCredit(DeleteMovieCreditRequest.newBuilder().setId(id).build())
        return id
    }
}