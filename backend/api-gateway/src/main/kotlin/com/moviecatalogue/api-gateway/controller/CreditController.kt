package com.moviecatalogue.api_gateway.controller

import com.moviecatalogue.api_gateway.mapper.toMovieCreditDto
import com.moviecatalogue.api_gateway.mapper.toPersonCreditDto
import com.moviecatalogue.api_gateway.mapper.toProto
import com.moviecatalogue.api_gateway.model.MovieCreditDto
import com.moviecatalogue.api_gateway.model.MovieCreditRole
import com.moviecatalogue.api_gateway.model.MovieDto
import com.moviecatalogue.api_gateway.model.PersonCreditDto
import com.moviecatalogue.api_gateway.model.PersonDto
import com.moviecatalogue.catalogue.v1.ListMovieCreditsRequest
import com.moviecatalogue.catalogue.v1.ListPersonCreditsRequest
import com.moviecatalogue.catalogue.v1.MovieCreditServiceGrpc
import org.springframework.graphql.data.method.annotation.Argument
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
}