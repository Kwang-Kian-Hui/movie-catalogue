package com.moviecatalogue.media_service.service

import com.moviecatalogue.media_service.exception.InvalidInputException
import com.moviecatalogue.media_service.fakes.FakeMovieArtStorage
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource

class MovieArtServiceTest {
    private val storage = FakeMovieArtStorage()
    private val service = MovieArtService(storage)

    @ParameterizedTest(name = "should accept content type {0}")
    @ValueSource(strings = ["image/jpeg", "image/png", "image/webp"])
    fun `should create upload url for allowed content type`(type: String) {
        val result = service.createUploadUrl(type)

        assertEquals(type, storage.lastContentType)
        assertEquals("movie-art/${result.movieArtId}", storage.lastKey)
    }

    @ParameterizedTest(name = "should reject content type \"{0}\"")
    @ValueSource(strings = ["", " ", "image/gif", "image/svg+xml", "application/pdf", "IMAGE/PNG", " image/png", "image/png; charset=binary"])
    fun `should throw InvalidInputException for unsupported content type`(type: String) {
        assertThrows<InvalidInputException> { service.createUploadUrl(type) }
    }

    @Test
    fun `should not call storage for unsupported content type`() {
        assertThrows<InvalidInputException> { service.createUploadUrl("image/gif") }

        assertNull(storage.lastKey)
    }

    @Test
    fun `should return presigned url and expiry in seconds`() {
        val result = service.createUploadUrl("image/png")

        assertEquals("http://storage.test/movie-art/${result.movieArtId}?signed=1", result.url)
        assertEquals(MovieArtService.UPLOAD_URL_TTL.seconds.toInt(), result.expiresInSeconds)
    }

    @Test
    fun `should request the upload url with the configured ttl`() {
        service.createUploadUrl("image/png")

        assertEquals(MovieArtService.UPLOAD_URL_TTL, storage.lastTtl)
    }

    @Test
    fun `should generate a different id for every request`() {
        val ids = (1..50).map { service.createUploadUrl("image/png").movieArtId }.toSet()

        assertEquals(50, ids.size)
    }

    @Test
    fun `should propagate storage failures`() {
        storage.failWith = IllegalStateException("storage down")

        assertThrows<IllegalStateException> { service.createUploadUrl("image/png") }
    }
}