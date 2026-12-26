package com.moviecatalogue.catalogue_service.grpc

import com.moviecatalogue.catalogue.v1.SearchRequest
import com.moviecatalogue.catalogue.v1.SearchResponse
import com.moviecatalogue.catalogue.v1.SearchServiceGrpc
import com.moviecatalogue.catalogue_service.service.SearchService
import io.grpc.stub.StreamObserver
import org.springframework.grpc.server.service.GrpcService

@GrpcService
class SearchGrpcService(
    private val searchService: SearchService,
) : SearchServiceGrpc.SearchServiceImplBase() {

    override fun search(
        request: SearchRequest,
        observer: StreamObserver<SearchResponse>,
    ) = reply(observer) {
        val result = searchService.search(request.query, request.limit)
        SearchResponse.newBuilder()
            .addAllMovies(result.movies.map { it.toProto() })
            .addAllPeople(result.people.map { it.toProto() })
            .build()
    }
}