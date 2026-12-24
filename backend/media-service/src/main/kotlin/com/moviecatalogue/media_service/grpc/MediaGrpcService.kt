package com.moviecatalogue.media_service.grpc

import com.moviecatalogue.media_service.exception.InvalidInputException
import com.moviecatalogue.media_service.service.MovieArtService
import com.moviecatalogue.media.v1.CreateMovieArtUploadUrlRequest
import com.moviecatalogue.media.v1.CreateMovieArtUploadUrlResponse
import com.moviecatalogue.media.v1.MediaServiceGrpc
import io.grpc.Status
import io.grpc.stub.StreamObserver
import org.slf4j.LoggerFactory
import org.springframework.grpc.server.service.GrpcService

@GrpcService
class MediaGrpcService(
    private val movieArts: MovieArtService,
) : MediaServiceGrpc.MediaServiceImplBase() {

    private val log = LoggerFactory.getLogger(javaClass)

    override fun createMovieArtUploadUrl(
        request: CreateMovieArtUploadUrlRequest,
        observer: StreamObserver<CreateMovieArtUploadUrlResponse>,
    ) = observer.reply {
        val result = movieArts.createUploadUrl(request.contentType)
        CreateMovieArtUploadUrlResponse.newBuilder()
            .setMovieArtId(result.movieArtId)
            .setUploadUrl(result.url)
            .setExpiresInSeconds(result.expiresInSeconds)
            .build()
    }

    private fun <T> StreamObserver<T>.reply(block: () -> T) {
        try {
            onNext(block())
            onCompleted()
        } catch (e: InvalidInputException) {
            onError(Status.INVALID_ARGUMENT.withDescription(e.message).asRuntimeException())
        } catch (e: Exception) {
            log.error("Unhandled error in gRPC call", e)
            onError(Status.INTERNAL.withDescription("internal error").asRuntimeException())
        }
    }
}