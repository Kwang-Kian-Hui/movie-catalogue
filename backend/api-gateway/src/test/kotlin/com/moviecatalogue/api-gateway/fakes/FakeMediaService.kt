package com.moviecatalogue.api_gateway.fakes

import com.moviecatalogue.media.v1.GetMovieArtDownloadUrlRequest
import com.moviecatalogue.media.v1.GetMovieArtDownloadUrlResponse
import com.moviecatalogue.media.v1.MediaServiceGrpc
import io.grpc.stub.StreamObserver

class FakeMediaService : MediaServiceGrpc.MediaServiceImplBase() {
    override fun getMovieArtDownloadUrl(
        request: GetMovieArtDownloadUrlRequest,
        observer: StreamObserver<GetMovieArtDownloadUrlResponse>,
    ) {
        observer.onNext(
            GetMovieArtDownloadUrlResponse.newBuilder()
                .setUrl("http://art.test/movie-art/${request.movieArtId}")
                .build(),
        )
        observer.onCompleted()
    }
}