package com.moviecatalogue.api_gateway.fakes

import com.moviecatalogue.media.v1.CreateMovieArtUploadUrlRequest
import com.moviecatalogue.media.v1.CreateMovieArtUploadUrlResponse
import com.moviecatalogue.media.v1.GetMovieArtDownloadUrlRequest
import com.moviecatalogue.media.v1.GetMovieArtDownloadUrlResponse
import com.moviecatalogue.media.v1.MediaServiceGrpc
import io.grpc.Status
import io.grpc.stub.StreamObserver

class FakeMediaService : MediaServiceGrpc.MediaServiceImplBase() {
    var failWith: Status? = null
    var lastUploadContentType: String? = null

    fun reset() {
        failWith = null
        lastUploadContentType = null
    }

    override fun createMovieArtUploadUrl(
        request: CreateMovieArtUploadUrlRequest,
        observer: StreamObserver<CreateMovieArtUploadUrlResponse>,
    ) {
        lastUploadContentType = request.contentType
        val failure = failWith
        if (failure != null) {
            observer.onError(failure.asRuntimeException())
            return
        }
        observer.onNext(
            CreateMovieArtUploadUrlResponse.newBuilder()
                .setMovieArtId("art-new")
                .setUploadUrl("http://upload.test/movie-art/art-new")
                .setExpiresInSeconds(300)
                .build(),
        )
        observer.onCompleted()
    }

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