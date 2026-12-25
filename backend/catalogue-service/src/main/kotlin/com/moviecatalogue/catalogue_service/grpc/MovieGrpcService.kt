package com.moviecatalogue.catalogue_service.grpc

import com.moviecatalogue.catalogue.v1.ListGenresRequest
import com.moviecatalogue.catalogue.v1.ListGenresResponse
import com.moviecatalogue.catalogue.v1.MovieServiceGrpc
import com.moviecatalogue.catalogue.v1.Genre as GenreProto
import com.moviecatalogue.catalogue_service.service.GenreService
import io.grpc.stub.StreamObserver
import org.springframework.grpc.server.service.GrpcService

@GrpcService
class MovieGrpcService(
    private val genreService: GenreService,
) : MovieServiceGrpc.MovieServiceImplBase() {

    override fun listGenres(
        request: ListGenresRequest,
        observer: StreamObserver<ListGenresResponse>,
    ) = reply(observer) {
        ListGenresResponse.newBuilder()
            .addAllGenres(
                genreService.listGenres().map {
                    GenreProto.newBuilder()
                        .setId(it.id.toString())
                        .setName(it.name)
                        .build()
                },
            )
            .build()
    }
}