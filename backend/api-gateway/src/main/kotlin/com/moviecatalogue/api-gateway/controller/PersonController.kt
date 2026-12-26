package com.moviecatalogue.api_gateway.controller

import com.moviecatalogue.api_gateway.mapper.toDto
import com.moviecatalogue.api_gateway.mapper.toProto
import com.moviecatalogue.api_gateway.mapper.toCreateRequest
import com.moviecatalogue.api_gateway.mapper.toUpdateRequest
import com.moviecatalogue.api_gateway.model.MovieCreditRole
import com.moviecatalogue.api_gateway.model.PersonDto
import com.moviecatalogue.api_gateway.model.PersonPageDto
import com.moviecatalogue.api_gateway.model.PersonInputDto
import com.moviecatalogue.catalogue.v1.DeletePersonRequest
import com.moviecatalogue.catalogue.v1.GetPersonRequest
import com.moviecatalogue.catalogue.v1.ListPeopleRequest
import com.moviecatalogue.catalogue.v1.PageRequest
import com.moviecatalogue.catalogue.v1.PersonServiceGrpc
import org.springframework.graphql.data.method.annotation.Argument
import org.springframework.graphql.data.method.annotation.MutationMapping
import org.springframework.graphql.data.method.annotation.QueryMapping
import org.springframework.stereotype.Controller

@Controller
class PersonController(
    private val personStub: PersonServiceGrpc.PersonServiceBlockingStub,
) {
    @QueryMapping
    fun person(@Argument id: String): PersonDto =
        personStub.getPerson(GetPersonRequest.newBuilder().setId(id).build())
            .person
            .toDto()

    @QueryMapping
    fun people(
        @Argument page: Int,
        @Argument size: Int?,
        @Argument role: MovieCreditRole?,
    ): PersonPageDto {
        val request = ListPeopleRequest.newBuilder()
            .setPage(PageRequest.newBuilder().setPage(page).setSize(size ?: 0))

        role?.let { request.setRole(it.toProto()) }

        return personStub.listPeople(request.build()).toDto()
    }

    @MutationMapping
    fun createPerson(@Argument input: PersonInputDto): PersonDto =
        personStub.createPerson(input.toCreateRequest()).person.toDto()

    @MutationMapping
    fun updatePerson(@Argument id: String, @Argument input: PersonInputDto): PersonDto =
        personStub.updatePerson(input.toUpdateRequest(id)).person.toDto()

    @MutationMapping
    fun deletePerson(@Argument id: String): String {
        personStub.deletePerson(DeletePersonRequest.newBuilder().setId(id).build())
        return id
    }
}