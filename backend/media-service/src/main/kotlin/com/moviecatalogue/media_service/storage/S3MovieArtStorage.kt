package com.moviecatalogue.media_service.storage

import com.moviecatalogue.media_service.config.S3Properties
import org.springframework.stereotype.Component
import software.amazon.awssdk.services.s3.model.PutObjectRequest
import software.amazon.awssdk.services.s3.presigner.S3Presigner
import java.time.Duration

@Component
class S3MovieArtStorage(
    private val presigner: S3Presigner,
    private val props: S3Properties,
) : MovieArtStorage {

    override fun presignUpload(key: String, contentType: String, ttl: Duration): String {
        val put = PutObjectRequest.builder()
            .bucket(props.bucket)
            .key(key)
            .contentType(contentType) 
            .build()
        return presigner.presignPutObject {
            it.signatureDuration(ttl).putObjectRequest(put)
        }.url().toString()
    }
}