package com.moviecatalogue.media_service.storage

import com.moviecatalogue.media_service.config.S3Properties
import com.moviecatalogue.media_service.model.StoredObject
import org.springframework.stereotype.Component
import software.amazon.awssdk.services.s3.model.S3Exception
import software.amazon.awssdk.services.s3.model.PutObjectRequest
import software.amazon.awssdk.services.s3.presigner.S3Presigner
import software.amazon.awssdk.services.s3.S3Client
import java.time.Duration

@Component
class S3MovieArtStorage(
    private val presigner: S3Presigner,
    private val s3: S3Client,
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

    override fun head(key: String): StoredObject? =
        try {
            val r = s3.headObject { it.bucket(props.bucket).key(key) }
            StoredObject(r.contentType() ?: "", r.contentLength())
        } catch (e: S3Exception) {
            if (e.statusCode() == 404) null else throw e
        }

    override fun delete(key: String) {
        s3.deleteObject { it.bucket(props.bucket).key(key) }
    }
    
    override fun publicUrl(key: String): String = "${props.publicEndpoint.toString().trimEnd('/')}/${props.bucket}/$key"
}