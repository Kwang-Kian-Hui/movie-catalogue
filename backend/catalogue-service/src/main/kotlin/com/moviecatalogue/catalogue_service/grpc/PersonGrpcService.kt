package com.moviecatalogue.catalogue_service.grpc

import com.moviecatalogue.catalogue.v1.CreatePersonRequest
import com.moviecatalogue.catalogue.v1.CreatePersonResponse
import com.moviecatalogue.catalogue.v1.DeletePersonRequest
import com.moviecatalogue.catalogue.v1.DeletePersonResponse
import com.moviecatalogue.catalogue.v1.GetPersonRequest
import com.moviecatalogue.catalogue.v1.GetPersonResponse
import com.moviecatalogue.catalogue.v1.ListPeopleRequest
import com.moviecatalogue.catalogue.v1.ListPeopleResponse
import com.moviecatalogue.catalogue.v1.PersonServiceGrpc
import com.moviecatalogue.catalogue.v1.UpdatePersonRequest
import com.moviecatalogue.catalogue.v1.UpdatePersonResponse
import com.moviecatalogue.catalogue_service.model.PersonListQuery
import com.moviecatalogue.catalogue_service.service.PersonService
import io.grpc.stub.StreamObserver
import org.springframework.grpc.server.service.GrpcService

@GrpcService
class PersonGrpcService(
    private val personService: PersonService,
) : PersonServiceGrpc.PersonServiceImplBase() {
    override fun createPerson(
        request: CreatePersonRequest,
        observer: StreamObserver<CreatePersonResponse>,
    ) = reply(observer) {
        CreatePersonResponse.newBuilder()
            .setPerson(personService.createPerson(request.toInput()).toProto())
            .build()
    }

    override fun getPerson(
        request: GetPersonRequest,
        observer: StreamObserver<GetPersonResponse>,
    ) = reply(observer) {
        GetPersonResponse.newBuilder()
            .setPerson(personService.getPerson(request.id).toProto())
            .build()
    }

    override fun listPeople(
        request: ListPeopleRequest,
        observer: StreamObserver<ListPeopleResponse>,
    ) = reply(observer) {
        val result = personService.listPeople(
            PersonListQuery(
                page = request.page.page,
                size = request.page.size,
                role = if (request.hasRole()) request.role.toDomain() else null,
            ),
        )
        ListPeopleResponse.newBuilder()
            .addAllPeople(result.items.map { it.toProto() })
            .setPageInfo(result.toPageInfo())
            .build()
    }

    override fun updatePerson(
        request: UpdatePersonRequest,
        observer: StreamObserver<UpdatePersonResponse>,
    ) = reply(observer) {
        UpdatePersonResponse.newBuilder()
            .setPerson(personService.updatePerson(request.id, request.toInput()).toProto())
            .build()
    }

    override fun deletePerson(
        request: DeletePersonRequest,
        observer: StreamObserver<DeletePersonResponse>,
    ) = reply(observer) {
        personService.deletePerson(request.id)
        DeletePersonResponse.getDefaultInstance()
    }
}