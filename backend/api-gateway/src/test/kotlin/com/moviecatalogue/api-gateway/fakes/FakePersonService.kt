package com.moviecatalogue.api_gateway.fakes

import com.moviecatalogue.catalogue.v1.CreatePersonRequest
import com.moviecatalogue.catalogue.v1.CreatePersonResponse
import com.moviecatalogue.catalogue.v1.DeletePersonRequest
import com.moviecatalogue.catalogue.v1.DeletePersonResponse
import com.moviecatalogue.catalogue.v1.GetPersonRequest
import com.moviecatalogue.catalogue.v1.GetPersonResponse
import com.moviecatalogue.catalogue.v1.ListPeopleRequest
import com.moviecatalogue.catalogue.v1.ListPeopleResponse
import com.moviecatalogue.catalogue.v1.Person
import com.moviecatalogue.catalogue.v1.PersonServiceGrpc
import com.moviecatalogue.catalogue.v1.UpdatePersonRequest
import com.moviecatalogue.catalogue.v1.UpdatePersonResponse
import io.grpc.Status
import io.grpc.stub.StreamObserver

class FakePersonService : PersonServiceGrpc.PersonServiceImplBase() {
    var people: Map<String, Person> = emptyMap()
    var listPeopleResponse: ListPeopleResponse = ListPeopleResponse.getDefaultInstance()
    var lastListPeopleRequest: ListPeopleRequest? = null

    var createFailWith: Status? = null
    var deleteFailWith: Status? = null
    var lastCreateRequest: CreatePersonRequest? = null
    var lastUpdateRequest: UpdatePersonRequest? = null
    val deletedIds = mutableListOf<String>()

    fun reset() {
        people = emptyMap()
        listPeopleResponse = ListPeopleResponse.getDefaultInstance()
        lastListPeopleRequest = null
        createFailWith = null
        deleteFailWith = null
        lastCreateRequest = null
        lastUpdateRequest = null
        deletedIds.clear()
    }

    override fun getPerson(request: GetPersonRequest, observer: StreamObserver<GetPersonResponse>) {
        val person = people[request.id]
        if (person == null) {
            observer.onError(Status.NOT_FOUND.withDescription("person not found").asRuntimeException())
            return
        }
        observer.onNext(GetPersonResponse.newBuilder().setPerson(person).build())
        observer.onCompleted()
    }

    override fun listPeople(request: ListPeopleRequest, observer: StreamObserver<ListPeopleResponse>) {
        lastListPeopleRequest = request
        observer.onNext(listPeopleResponse)
        observer.onCompleted()
    }

    override fun createPerson(request: CreatePersonRequest, observer: StreamObserver<CreatePersonResponse>) {
        lastCreateRequest = request
        val failure = createFailWith
        if (failure != null) {
            observer.onError(failure.asRuntimeException())
            return
        }
        val person = TestData.person(
            id = "new-p1",
            name = request.name,
            birthDate = if (request.hasBirthDate()) request.birthDate else null,
            description = if (request.hasDescription()) request.description else null,
        )
        people = people + (person.id to person)
        observer.onNext(CreatePersonResponse.newBuilder().setPerson(person).build())
        observer.onCompleted()
    }

    override fun updatePerson(request: UpdatePersonRequest, observer: StreamObserver<UpdatePersonResponse>) {
        lastUpdateRequest = request
        if (request.id !in people) {
            observer.onError(Status.NOT_FOUND.withDescription("person not found").asRuntimeException())
            return
        }
        val person = TestData.person(
            id = request.id,
            name = request.name,
            birthDate = if (request.hasBirthDate()) request.birthDate else null,
            description = if (request.hasDescription()) request.description else null,
        )
        people = people + (person.id to person)
        observer.onNext(UpdatePersonResponse.newBuilder().setPerson(person).build())
        observer.onCompleted()
    }

    override fun deletePerson(request: DeletePersonRequest, observer: StreamObserver<DeletePersonResponse>) {
        val failure = deleteFailWith
        if (failure != null) {
            observer.onError(failure.asRuntimeException())
            return
        }
        if (request.id !in people) {
            observer.onError(Status.NOT_FOUND.withDescription("person not found").asRuntimeException())
            return
        }
        people = people - request.id
        deletedIds += request.id
        observer.onNext(DeletePersonResponse.getDefaultInstance())
        observer.onCompleted()
    }
}