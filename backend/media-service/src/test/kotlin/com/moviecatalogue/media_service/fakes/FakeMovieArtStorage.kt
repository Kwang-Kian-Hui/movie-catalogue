package com.moviecatalogue.media_service.fakes

import com.moviecatalogue.media_service.model.StoredObject
import com.moviecatalogue.media_service.storage.MovieArtStorage
import java.time.Duration

class FakeMovieArtStorage : MovieArtStorage {
    var lastKey: String? = null
    var lastContentType: String? = null
    var lastTtl: Duration? = null
    // used for simulating storage failure
    var failWith: RuntimeException? = null 
    var failOnDelete = false

    val objects = mutableMapOf<String, StoredObject>()
    val deletedKeys = mutableListOf<String>()

    fun put(key: String, contentType: String, sizeBytes: Long) {
        objects[key] = StoredObject(contentType, sizeBytes)
    }

    override fun presignUpload(key: String, contentType: String, ttl: Duration): String {
        failWith?.let { throw it }
        lastKey = key
        lastContentType = contentType
        lastTtl = ttl
        return "http://storage.test/$key?signed=1"
    }

    override fun head(key: String): StoredObject? {
        failWith?.let { throw it }
        return objects[key]
    }

    override fun delete(key: String) {
        if (failOnDelete) throw RuntimeException("delete failed")
        deletedKeys += key
        objects.remove(key)
    }
    
    override fun publicUrl(key: String): String = "http://public.test/$key"
}