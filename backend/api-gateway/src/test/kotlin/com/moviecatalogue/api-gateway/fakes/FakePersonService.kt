package com.moviecatalogue.api_gateway.fakes

import com.moviecatalogue.catalogue.v1.GetPersonRequest
import com.moviecatalogue.catalogue.v1.GetPersonResponse
import com.moviecatalogue.catalogue.v1.ListPeopleRequest
import com.moviecatalogue.catalogue.v1.ListPeopleResponse
import com.moviecatalogue.catalogue.v1.Person
import com.moviecatalogue.catalogue.v1.PersonServiceGrpc
import io.grpc.Status
import io.grpc.stub.StreamObserver

class FakePersonService : PersonServiceGrpc.PersonServiceImplBase() {
    var people: Map<String, Person> = emptyMap()
    var listPeopleResponse: ListPeopleResponse = ListPeopleResponse.getDefaultInstance()
    var lastListPeopleRequest: ListPeopleRequest? = null

    fun reset() {
        people = emptyMap()
        listPeopleResponse = ListPeopleResponse.getDefaultInstance()
        lastListPeopleRequest = null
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
}