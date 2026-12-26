package com.moviecatalogue.api_gateway.fakes

import com.moviecatalogue.catalogue.v1.AddMovieCreditRequest
import com.moviecatalogue.catalogue.v1.AddMovieCreditResponse
import com.moviecatalogue.catalogue.v1.DeleteMovieCreditRequest
import com.moviecatalogue.catalogue.v1.DeleteMovieCreditResponse
import com.moviecatalogue.catalogue.v1.ListMovieCreditsRequest
import com.moviecatalogue.catalogue.v1.ListMovieCreditsResponse
import com.moviecatalogue.catalogue.v1.ListPersonCreditsRequest
import com.moviecatalogue.catalogue.v1.ListPersonCreditsResponse
import com.moviecatalogue.catalogue.v1.MovieCredit
import com.moviecatalogue.catalogue.v1.MovieCreditServiceGrpc
import com.moviecatalogue.catalogue.v1.UpdateMovieCreditRequest
import com.moviecatalogue.catalogue.v1.UpdateMovieCreditResponse
import io.grpc.Status
import io.grpc.stub.StreamObserver

class FakeMovieCreditService : MovieCreditServiceGrpc.MovieCreditServiceImplBase() {
    var creditsByMovie: Map<String, List<MovieCredit>> = emptyMap()
    var creditsByPerson: Map<String, List<MovieCredit>> = emptyMap()
    var lastListMovieCreditsRequest: ListMovieCreditsRequest? = null

    var failWith: Status? = null
    var lastAddRequest: AddMovieCreditRequest? = null
    var lastUpdateRequest: UpdateMovieCreditRequest? = null
    val deletedIds = mutableListOf<String>()

    fun reset() {
        creditsByMovie = emptyMap()
        creditsByPerson = emptyMap()
        lastListMovieCreditsRequest = null
        failWith = null
        lastAddRequest = null
        lastUpdateRequest = null
        deletedIds.clear()
    }

    override fun listMovieCredits(
        request: ListMovieCreditsRequest,
        observer: StreamObserver<ListMovieCreditsResponse>,
    ) {
        lastListMovieCreditsRequest = request
        observer.onNext(
            ListMovieCreditsResponse.newBuilder()
                .addAllCredits(creditsByMovie[request.movieId].orEmpty())
                .build(),
        )
        observer.onCompleted()
    }

    override fun listPersonCredits(
        request: ListPersonCreditsRequest,
        observer: StreamObserver<ListPersonCreditsResponse>,
    ) {
        observer.onNext(
            ListPersonCreditsResponse.newBuilder()
                .addAllCredits(creditsByPerson[request.personId].orEmpty())
                .build(),
        )
        observer.onCompleted()
    }

    override fun addMovieCredit(
        request: AddMovieCreditRequest,
        observer: StreamObserver<AddMovieCreditResponse>,
    ) {
        lastAddRequest = request
        val failure = failWith
        if (failure != null) {
            observer.onError(failure.asRuntimeException())
            return
        }
        val credit = TestData.credit(
            id = "new-c1",
            movieId = request.movieId,
            personId = request.personId,
            role = request.role,
            characterName = if (request.hasCharacterName()) request.characterName else null,
        )
        observer.onNext(AddMovieCreditResponse.newBuilder().setCredit(credit).build())
        observer.onCompleted()
    }

    override fun updateMovieCredit(
        request: UpdateMovieCreditRequest,
        observer: StreamObserver<UpdateMovieCreditResponse>,
    ) {
        lastUpdateRequest = request
        val failure = failWith
        if (failure != null) {
            observer.onError(failure.asRuntimeException())
            return
        }
        val credit = TestData.credit(
            id = request.id,
            movieId = "m1",
            personId = "p1",
            role = request.role,
            characterName = if (request.hasCharacterName()) request.characterName else null,
        )
        observer.onNext(UpdateMovieCreditResponse.newBuilder().setCredit(credit).build())
        observer.onCompleted()
    }

    override fun deleteMovieCredit(
        request: DeleteMovieCreditRequest,
        observer: StreamObserver<DeleteMovieCreditResponse>,
    ) {
        val failure = failWith
        if (failure != null) {
            observer.onError(failure.asRuntimeException())
            return
        }
        deletedIds += request.id
        observer.onNext(DeleteMovieCreditResponse.getDefaultInstance())
        observer.onCompleted()
    }
}