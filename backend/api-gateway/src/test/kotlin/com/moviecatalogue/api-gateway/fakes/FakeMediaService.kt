package com.moviecatalogue.api_gateway.fakes

import com.moviecatalogue.media.v1.ConfirmMovieArtUploadRequest
import com.moviecatalogue.media.v1.ConfirmMovieArtUploadResponse
import com.moviecatalogue.media.v1.CreateMovieArtUploadUrlRequest
import com.moviecatalogue.media.v1.CreateMovieArtUploadUrlResponse
import com.moviecatalogue.media.v1.DeleteMovieArtRequest
import com.moviecatalogue.media.v1.DeleteMovieArtResponse
import com.moviecatalogue.media.v1.GetMovieArtDownloadUrlRequest
import com.moviecatalogue.media.v1.GetMovieArtDownloadUrlResponse
import com.moviecatalogue.media.v1.MediaServiceGrpc
import io.grpc.Status
import io.grpc.stub.StreamObserver

class FakeMediaService : MediaServiceGrpc.MediaServiceImplBase() {
    var failWith: Status? = null
    var confirmFailWith: Status? = null
    var deleteFailWith: Status? = null

    var lastUploadContentType: String? = null
    val confirmedArtIds = mutableListOf<String>()
    val deletedArtIds = mutableListOf<String>()

    fun reset() {
        failWith = null
        confirmFailWith = null
        deleteFailWith = null
        lastUploadContentType = null
        confirmedArtIds.clear()
        deletedArtIds.clear()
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

    override fun confirmMovieArtUpload(
        request: ConfirmMovieArtUploadRequest,
        observer: StreamObserver<ConfirmMovieArtUploadResponse>,
    ) {
        val failure = confirmFailWith
        if (failure != null) {
            observer.onError(failure.asRuntimeException())
            return
        }
        confirmedArtIds += request.movieArtId
        observer.onNext(ConfirmMovieArtUploadResponse.newBuilder().setMovieArtId(request.movieArtId).build())
        observer.onCompleted()
    }

    override fun deleteMovieArt(
        request: DeleteMovieArtRequest,
        observer: StreamObserver<DeleteMovieArtResponse>,
    ) {
        val failure = deleteFailWith
        if (failure != null) {
            observer.onError(failure.asRuntimeException())
            return
        }
        deletedArtIds += request.movieArtId
        observer.onNext(DeleteMovieArtResponse.getDefaultInstance())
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