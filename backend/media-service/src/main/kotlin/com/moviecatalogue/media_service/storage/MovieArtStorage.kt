package com.moviecatalogue.media_service.storage

import java.time.Duration

interface MovieArtStorage {
    fun presignUpload(key: String, contentType: String, ttl: Duration): String
}