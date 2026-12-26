package com.moviecatalogue.api_gateway.fakes

import com.moviecatalogue.catalogue.v1.ListMovieCreditsRequest
import com.moviecatalogue.catalogue.v1.ListMovieCreditsResponse
import com.moviecatalogue.catalogue.v1.ListPersonCreditsRequest
import com.moviecatalogue.catalogue.v1.ListPersonCreditsResponse
import com.moviecatalogue.catalogue.v1.MovieCredit
import com.moviecatalogue.catalogue.v1.MovieCreditServiceGrpc
import io.grpc.stub.StreamObserver

class FakeMovieCreditService : MovieCreditServiceGrpc.MovieCreditServiceImplBase() {
    var creditsByMovie: Map<String, List<MovieCredit>> = emptyMap()
    var creditsByPerson: Map<String, List<MovieCredit>> = emptyMap()
    var lastListMovieCreditsRequest: ListMovieCreditsRequest? = null

    fun reset() {
        creditsByMovie = emptyMap()
        creditsByPerson = emptyMap()
        lastListMovieCreditsRequest = null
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
}