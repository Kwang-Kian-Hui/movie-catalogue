package com.moviecatalogue.media_service.config

import org.springframework.boot.context.properties.ConfigurationProperties
import java.net.URI

@ConfigurationProperties(prefix = "moviecatalogue.s3")
data class S3Properties(
    val endpoint: URI,
    val publicEndpoint: URI,
    val region: String,
    val accessKey: String,
    val secretKey: String,
    val bucket: String,
)