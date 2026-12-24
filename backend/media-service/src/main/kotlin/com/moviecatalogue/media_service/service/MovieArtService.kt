package com.moviecatalogue.media_service.service

import com.moviecatalogue.media_service.exception.InvalidInputException
import com.moviecatalogue.media_service.storage.MovieArtStorage
import com.moviecatalogue.media_service.model.UploadUrl
import org.springframework.stereotype.Service
import java.time.Duration
import java.util.UUID

@Service
class MovieArtService(private val storage: MovieArtStorage) {
    companion object {
        val ALLOWED_CONTENT_TYPES = setOf("image/jpeg", "image/png", "image/webp")
        val UPLOAD_URL_TTL: Duration = Duration.ofMinutes(10)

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
}