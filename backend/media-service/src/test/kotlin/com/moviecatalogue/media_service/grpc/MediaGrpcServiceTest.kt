package com.moviecatalogue.media_service.grpc

import com.moviecatalogue.media_service.fakes.FakeMovieArtStorage
import com.moviecatalogue.media_service.fakes.RecordingObserver
import com.moviecatalogue.media_service.service.MovieArtService
import com.moviecatalogue.media.v1.CreateMovieArtUploadUrlRequest
import com.moviecatalogue.media.v1.CreateMovieArtUploadUrlResponse
import io.grpc.Status
import io.grpc.StatusRuntimeException
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test

class MediaGrpcServiceTest {
    private val storage = FakeMovieArtStorage()
    private val grpc = MediaGrpcService(MovieArtService(storage))

    private fun create(contentType: String): RecordingObserver<CreateMovieArtUploadUrlResponse> {
        val observer = RecordingObserver<CreateMovieArtUploadUrlResponse>()
        grpc.createMovieArtUploadUrl(
            CreateMovieArtUploadUrlRequest.newBuilder().setContentType(contentType).build(),
            observer,
        )
        return observer
    }

    @Test
    fun `should return id, url and expiry for a valid request`() {
        val observer = create("image/png")

        assertTrue(observer.completed)
        assertNull(observer.error)
        val response = observer.values.single()
        assertTrue(response.movieArtId.isNotBlank())
        assertTrue(response.uploadUrl.startsWith("http://storage.test/movie-art/"))
        assertEquals(600, response.expiresInSeconds)
    }

    @Test
    fun `should return INVALID_ARGUMENT for unsupported content type`() {
        val observer = create("image/gif")

        assertFalse(observer.completed)
        val error = observer.error as StatusRuntimeException
        assertEquals(Status.Code.INVALID_ARGUMENT, error.status.code)
    }

    @Test
    fun `should return INTERNAL without leaking details when storage fails`() {
        storage.failWith = IllegalStateException("secret internal detail")

        val error = create("image/png").error as StatusRuntimeException

        assertEquals(Status.Code.INTERNAL, error.status.code)
        assertFalse(error.status.description!!.contains("secret"))
    }
}