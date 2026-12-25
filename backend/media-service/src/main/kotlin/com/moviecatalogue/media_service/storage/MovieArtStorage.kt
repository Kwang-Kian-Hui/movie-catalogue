package com.moviecatalogue.media_service.storage

import com.moviecatalogue.media_service.model.StoredObject
import java.time.Duration

interface MovieArtStorage {
    fun presignUpload(key: String, contentType: String, ttl: Duration): String

    fun head(key: String): StoredObject?

    fun delete(key: String)
    
    fun publicUrl(key: String): String
}