package com.moviecatalogue.media_service.fakes

import com.moviecatalogue.media_service.storage.MovieArtStorage
import java.time.Duration

class FakeMovieArtStorage : MovieArtStorage {
    var lastKey: String? = null
    var lastContentType: String? = null
    var lastTtl: Duration? = null
    // used for simulating storage failure
    var failWith: Exception? = null 

    override fun presignUpload(key: String, contentType: String, ttl: Duration): String {
        failWith?.let { throw it }
        lastKey = key
        lastContentType = contentType
        lastTtl = ttl
        return "http://storage.test/$key?signed=1"
    }
}