package com.moviecatalogue.media_service.service

import com.moviecatalogue.media_service.exception.InvalidInputException
import com.moviecatalogue.media_service.exception.NotFoundException
import com.moviecatalogue.media_service.storage.MovieArtStorage
import com.moviecatalogue.media_service.model.UploadUrl
import com.moviecatalogue.media_service.model.ConfirmedArt
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import java.time.Duration
import java.util.UUID

@Service
class MovieArtService(private val storage: MovieArtStorage) {
    private val log = LoggerFactory.getLogger(javaClass)

    companion object {
        val ALLOWED_CONTENT_TYPES = setOf("image/jpeg", "image/png", "image/webp")
        val UPLOAD_URL_TTL: Duration = Duration.ofMinutes(10)
        const val MAX_SIZE_BYTES = 5L * 1024 * 1024
        val SAFE_CHARACTERS_FOR_ID = Regex("^[A-Za-z0-9-]{1,64}$")

        fun objectKey(movieArtId: String) = "movie-art/$movieArtId"
    }

    fun createUploadUrl(contentType: String): UploadUrl {
        if (contentType !in ALLOWED_CONTENT_TYPES) {
            throw InvalidInputException("content_type must be one of $ALLOWED_CONTENT_TYPES")
        }
        val movieArtId = UUID.randomUUID().toString()
        val url = storage.presignUpload(objectKey(movieArtId), contentType, UPLOAD_URL_TTL)
        return UploadUrl(movieArtId, url, UPLOAD_URL_TTL.seconds.toInt())
    }

    fun confirmUpload(movieArtId: String): ConfirmedArt {
        validateSafeId(movieArtId)
        val key = objectKey(movieArtId)
        val stored = storage.head(key)
            ?: throw NotFoundException("No upload found for movie_art_id $movieArtId")

        val errorMessage = when {
            stored.contentType !in ALLOWED_CONTENT_TYPES -> "Unsupported content type: ${stored.contentType}"
            stored.sizeBytes <= 0 -> "File is empty"
            stored.sizeBytes > MAX_SIZE_BYTES -> "File exceeds $MAX_SIZE_BYTES bytes"
            else -> null
        }
        if (errorMessage != null) {
            deleteQuietly(key)
            throw InvalidInputException(errorMessage)
        }
        return ConfirmedArt(movieArtId, stored.contentType, stored.sizeBytes)
    }

    fun deleteArt(movieArtId: String) {
        validateSafeId(movieArtId)
        storage.delete(objectKey(movieArtId))
    }

    fun getDownloadUrl(movieArtId: String): String {
        validateSafeId(movieArtId)
        return storage.publicUrl(objectKey(movieArtId))
    }

    // =============== HELPER FUNCTION ===============

    private fun deleteQuietly(key: String) {
        try {
            storage.delete(key)
        } catch (e: Exception) {
            log.warn("Failed to delete rejected upload {}", key, e)
        }
    }

    private fun validateSafeId(movieArtId: String) {
        if (!SAFE_CHARACTERS_FOR_ID.matches(movieArtId)) {
            throw InvalidInputException("Invalid movie_art_id")
        }
    }
}