package com.moviecatalogue.api_gateway.service

import com.moviecatalogue.api_gateway.mapper.toCreateRequest
import com.moviecatalogue.api_gateway.mapper.toDto
import com.moviecatalogue.api_gateway.mapper.toUpdateRequest
import com.moviecatalogue.api_gateway.model.MovieDto
import com.moviecatalogue.api_gateway.model.MovieInputDto
import com.moviecatalogue.catalogue.v1.DeleteMovieRequest
import com.moviecatalogue.catalogue.v1.GetMovieRequest
import com.moviecatalogue.catalogue.v1.MovieServiceGrpc
import com.moviecatalogue.media.v1.ConfirmMovieArtUploadRequest
import com.moviecatalogue.media.v1.DeleteMovieArtRequest
import com.moviecatalogue.media.v1.MediaServiceGrpc
import io.grpc.StatusRuntimeException
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service

@Service
class MovieService(
    private val movieStub: MovieServiceGrpc.MovieServiceBlockingStub,
    private val mediaStub: MediaServiceGrpc.MediaServiceBlockingStub,
) {
    private val log = LoggerFactory.getLogger(MovieService::class.java)

    fun createMovie(input: MovieInputDto): MovieDto {
        val normalized = input.normalized()
        normalized.movieArtId?.let { confirmArt(it) }

        return movieStub.createMovie(normalized.toCreateRequest()).movie.toDto()
    }

    fun updateMovie(id: String, input: MovieInputDto): MovieDto {
        val normalized = input.normalized()

        val existing = movieStub.getMovie(GetMovieRequest.newBuilder().setId(id).build()).movie
        val oldArtId = if (existing.hasMovieArtId()) existing.movieArtId else null
        val newArtId = normalized.movieArtId

        if (newArtId != null && newArtId != oldArtId) {
            confirmArt(newArtId)
        }

        val updated = movieStub.updateMovie(normalized.toUpdateRequest(id)).movie.toDto()

        if (oldArtId != null && oldArtId != newArtId) {
            deleteArtQuietly(oldArtId)
        }

        return updated
    }

    fun deleteMovie(id: String): String {
        val response = movieStub.deleteMovie(DeleteMovieRequest.newBuilder().setId(id).build())

        if (response.hasMovieArtId()) {
            deleteArtQuietly(response.movieArtId)
        }

        return id
    }

    private fun confirmArt(artId: String) {
        mediaStub.confirmMovieArtUpload(
            ConfirmMovieArtUploadRequest.newBuilder().setMovieArtId(artId).build(),
        )
    }

    private fun deleteArtQuietly(artId: String) {
        try {
            mediaStub.deleteMovieArt(DeleteMovieArtRequest.newBuilder().setMovieArtId(artId).build())
        } catch (e: StatusRuntimeException) {
            log.warn("could not delete movie art {}: {}", artId, e.status)
        }
    }

    private fun MovieInputDto.normalized() =
        copy(movieArtId = movieArtId?.takeIf { it.isNotBlank() })
}