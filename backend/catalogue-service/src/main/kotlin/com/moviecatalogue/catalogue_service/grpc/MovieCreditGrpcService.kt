package com.moviecatalogue.catalogue_service.grpc

import com.moviecatalogue.catalogue.v1.AddMovieCreditRequest
import com.moviecatalogue.catalogue.v1.AddMovieCreditResponse
import com.moviecatalogue.catalogue.v1.ListMovieCreditsRequest
import com.moviecatalogue.catalogue.v1.ListMovieCreditsResponse
import com.moviecatalogue.catalogue.v1.ListPersonCreditsRequest
import com.moviecatalogue.catalogue.v1.ListPersonCreditsResponse
import com.moviecatalogue.catalogue.v1.MovieCreditServiceGrpc
import com.moviecatalogue.catalogue_service.service.MovieCreditService
import io.grpc.stub.StreamObserver
import org.springframework.grpc.server.service.GrpcService

@GrpcService
class MovieCreditGrpcService(
    private val creditService: MovieCreditService,
) : MovieCreditServiceGrpc.MovieCreditServiceImplBase() {

    override fun addMovieCredit(
        request: AddMovieCreditRequest,
        observer: StreamObserver<AddMovieCreditResponse>,
    ) = reply(observer) {
        val credit = creditService.addCredit(request.toInput())
        AddMovieCreditResponse.newBuilder()
            .setCredit(credit.toProto(withMovie = true, withPerson = true))
            .build()
    }

    override fun listMovieCredits(
        request: ListMovieCreditsRequest,
        observer: StreamObserver<ListMovieCreditsResponse>,
    ) = reply(observer) {
        val role = if (request.hasRole()) request.role.toDomain() else null
        ListMovieCreditsResponse.newBuilder()
            .addAllCredits(creditService.listForMovie(request.movieId, role).map { it.toProto(withPerson = true) })
            .build()
    }

    override fun listPersonCredits(
        request: ListPersonCreditsRequest,
        observer: StreamObserver<ListPersonCreditsResponse>,
    ) = reply(observer) {
        ListPersonCreditsResponse.newBuilder()
            .addAllCredits(creditService.listForPerson(request.personId).map { it.toProto(withMovie = true) })
            .build()
    }
}