package com.moviecatalogue.api_gateway.fakes

import com.moviecatalogue.catalogue.v1.SearchRequest
import com.moviecatalogue.catalogue.v1.SearchResponse
import com.moviecatalogue.catalogue.v1.SearchServiceGrpc
import io.grpc.Status
import io.grpc.stub.StreamObserver

class FakeSearchService : SearchServiceGrpc.SearchServiceImplBase() {
    var response: SearchResponse = SearchResponse.getDefaultInstance()
    var failWith: Status? = null
    var lastRequest: SearchRequest? = null

    fun reset() {
        response = SearchResponse.getDefaultInstance()
        failWith = null
        lastRequest = null
    }

    override fun search(request: SearchRequest, observer: StreamObserver<SearchResponse>) {
        lastRequest = request
        val failure = failWith
        if (failure != null) {
            observer.onError(failure.asRuntimeException())
            return
        }
        observer.onNext(response)
        observer.onCompleted()
    }
}