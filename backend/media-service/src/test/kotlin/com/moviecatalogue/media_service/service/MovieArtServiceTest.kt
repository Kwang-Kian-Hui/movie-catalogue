package com.moviecatalogue.media_service.service

import com.moviecatalogue.media_service.exception.InvalidInputException
import com.moviecatalogue.media_service.exception.NotFoundException
import com.moviecatalogue.media_service.fakes.FakeMovieArtStorage
import com.moviecatalogue.media_service.model.ConfirmedArt
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource


class MovieArtServiceTest {
    private val storage = FakeMovieArtStorage()
    private val service = MovieArtService(storage)
    private val movieArtId = "e57327f2-8ec8-4ce7-9916-cef9e7341d24"
    private val key = MovieArtService.objectKey(movieArtId)

    @Nested
    @DisplayName("createUploadUrl")
    inner class CreateUploadUrl {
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

    @Nested
    @DisplayName("confirmUpload")
    inner class ConfirmUpload {
        @ParameterizedTest(name = "should reject movie_art_id [{0}]")
        @ValueSource(strings = ["", "../secrets", "a/b", "id with space", "%2e%2e"])
        fun `should throw InvalidInputException for unsafe movie art ids without touching storage`(badId: String) {
            assertThrows<InvalidInputException> { service.confirmUpload(badId) }
            assertTrue(storage.deletedKeys.isEmpty())
        }

        @Test
        fun `should throw InvalidInputException for an id longer than 64 characters`() {
            assertThrows<InvalidInputException> { service.confirmUpload("a".repeat(65)) }
        }

        @Test
        fun `should confirm a valid upload and return its details`() {
            storage.put(key, "image/png", 1_000)

            val art = service.confirmUpload(movieArtId)

            assertEquals(ConfirmedArt(movieArtId, "image/png", 1_000), art)
            assertTrue(storage.deletedKeys.isEmpty())
        }

        @Test
        fun `should accept a file of exactly the max size`() {
            storage.put(key, "image/png", MovieArtService.MAX_SIZE_BYTES)
            assertEquals(MovieArtService.MAX_SIZE_BYTES, service.confirmUpload(movieArtId).sizeBytes)
        }

        @Test
        fun `should throw NotFoundException when nothing was uploaded`() {
            assertThrows<NotFoundException> { service.confirmUpload(movieArtId) }
        }

        @Test
        fun `should reject and delete a file over the max size`() {
            storage.put(key, "image/png", MovieArtService.MAX_SIZE_BYTES + 1)

            assertThrows<InvalidInputException> { service.confirmUpload(movieArtId) }
            assertEquals(listOf(key), storage.deletedKeys)
        }

        @Test
        fun `should reject and delete an empty file`() {
            storage.put(key, "image/png", 0)

            assertThrows<InvalidInputException> { service.confirmUpload(movieArtId) }
            assertEquals(listOf(key), storage.deletedKeys)
        }

        @Test
        fun `should reject and delete a stored file with an unsupported content type`() {
            storage.put(key, "application/pdf", 1_000)

            assertThrows<InvalidInputException> { service.confirmUpload(movieArtId) }
            assertEquals(listOf(key), storage.deletedKeys)
        }

        @Test
        fun `should still throw the rejection when cleanup fails`() {
            storage.put(key, "image/png", 0)
            storage.failOnDelete = true

            assertThrows<InvalidInputException> { service.confirmUpload(movieArtId) }
            assertTrue(storage.deletedKeys.isEmpty())
        }
    }

    @Nested
    @DisplayName("deleteArt")
    inner class DeleteArt {
        @Test
        fun `should delete the stored object`() {
            storage.put(key, "image/png", 1_000)

            service.deleteArt(movieArtId)

            assertEquals(listOf(key), storage.deletedKeys)
            assertTrue(storage.objects.isEmpty())
        }

        @Test
        fun `should succeed when the object does not exist`() {
            service.deleteArt(movieArtId)

            assertEquals(listOf(key), storage.deletedKeys)
        }

        @Test
        fun `should propagate storage failures`() {
            storage.failOnDelete = true

            assertThrows<RuntimeException> { service.deleteArt(movieArtId) }
        }

        @ParameterizedTest(name = "should reject movie_art_id [{0}]")
        @ValueSource(strings = ["", "../secrets", "a/b", "id with space", "%2e%2e"])
        fun `should throw InvalidInputException for unsafe movie art ids without touching storage`(badId: String) {
            assertThrows<InvalidInputException> { service.deleteArt(badId) }
            assertTrue(storage.deletedKeys.isEmpty())
        }
    }

    @Nested
    @DisplayName("getDownloadUrl")
    inner class GetDownloadUrl {
        @Test
        fun `should return the public url for a valid id`() {
            assertEquals("http://public.test/movie-art/$movieArtId", service.getDownloadUrl(movieArtId))
        }

        @Test
        fun `should not require the object to exist`() {
            assertTrue(storage.objects.isEmpty())

            service.getDownloadUrl(movieArtId)
        }

        @ParameterizedTest(name = "should reject movie_art_id [{0}]")
        @ValueSource(strings = ["", "../secrets", "a/b", "id with space", "%2e%2e"])
        fun `should throw InvalidInputException for unsafe movie art ids`(badId: String) {
            assertThrows<InvalidInputException> { service.getDownloadUrl(badId) }
        }

        @Test
        fun `should reject an id longer than 64 characters`() {
            assertThrows<InvalidInputException> { service.getDownloadUrl("a".repeat(65)) }
        }
    }
}