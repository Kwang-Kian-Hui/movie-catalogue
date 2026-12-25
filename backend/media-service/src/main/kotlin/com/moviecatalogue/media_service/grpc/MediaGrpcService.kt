package com.moviecatalogue.media_service.grpc

import com.moviecatalogue.media_service.exception.InvalidInputException
import com.moviecatalogue.media_service.exception.NotFoundException
import com.moviecatalogue.media_service.service.MovieArtService
import com.moviecatalogue.media.v1.CreateMovieArtUploadUrlRequest
import com.moviecatalogue.media.v1.CreateMovieArtUploadUrlResponse
import com.moviecatalogue.media.v1.ConfirmMovieArtUploadRequest
import com.moviecatalogue.media.v1.ConfirmMovieArtUploadResponse
import com.moviecatalogue.media.v1.DeleteMovieArtRequest
import com.moviecatalogue.media.v1.DeleteMovieArtResponse
import com.moviecatalogue.media.v1.GetMovieArtDownloadUrlRequest
import com.moviecatalogue.media.v1.GetMovieArtDownloadUrlResponse
import com.moviecatalogue.media.v1.MediaServiceGrpc
import io.grpc.Status
import io.grpc.stub.StreamObserver
import org.slf4j.LoggerFactory
import org.springframework.grpc.server.service.GrpcService

@GrpcService
class MediaGrpcService(
    private val service: MovieArtService,
) : MediaServiceGrpc.MediaServiceImplBase() {

    private val log = LoggerFactory.getLogger(javaClass)

    override fun createMovieArtUploadUrl(
        request: CreateMovieArtUploadUrlRequest,
        observer: StreamObserver<CreateMovieArtUploadUrlResponse>,
    ) = reply(observer) {
        val result = service.createUploadUrl(request.contentType)
        CreateMovieArtUploadUrlResponse.newBuilder()
            .setMovieArtId(result.movieArtId)
            .setUploadUrl(result.url)
            .setExpiresInSeconds(result.expiresInSeconds)
            .build()
    }

    private fun <T> reply(observer: StreamObserver<T>, block: () -> T) {
        try {
            observer.onNext(block())
            observer.onCompleted()
        } catch (e: InvalidInputException) {
            observer.onError(Status.INVALID_ARGUMENT.withDescription(e.message).asRuntimeException())
        } catch (e: NotFoundException) {
            observer.onError(Status.NOT_FOUND.withDescription(e.message).asRuntimeException())
        } catch (e: Exception) {
            log.error("Unhandled error in gRPC call", e)
            observer.onError(Status.INTERNAL.withDescription("internal error").asRuntimeException())
        }
    }

    override fun confirmMovieArtUpload(
        request: ConfirmMovieArtUploadRequest,
        observer: StreamObserver<ConfirmMovieArtUploadResponse>
    ) = reply(observer) {
        val art = service.confirmUpload(request.movieArtId)
        ConfirmMovieArtUploadResponse.newBuilder()
            .setMovieArtId(art.movieArtId)
            .setContentType(art.contentType)
            .setSizeBytes(art.sizeBytes)
            .build()
    }

    override fun deleteMovieArt(
        request: DeleteMovieArtRequest,
        observer: StreamObserver<DeleteMovieArtResponse>,
    ) = reply(observer) {
        service.deleteArt(request.movieArtId)
        DeleteMovieArtResponse.getDefaultInstance()
    }

    override fun getMovieArtDownloadUrl(
        request: GetMovieArtDownloadUrlRequest,
        observer: StreamObserver<GetMovieArtDownloadUrlResponse>,
    ) = reply(observer) {
        GetMovieArtDownloadUrlResponse.newBuilder()
            .setUrl(service.getDownloadUrl(request.movieArtId))
            .build()
    }
}