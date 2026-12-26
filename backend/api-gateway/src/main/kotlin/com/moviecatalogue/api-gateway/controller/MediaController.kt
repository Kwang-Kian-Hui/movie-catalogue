package com.moviecatalogue.api_gateway.controller

import com.moviecatalogue.api_gateway.mapper.toDto
import com.moviecatalogue.api_gateway.model.MovieArtUploadDto
import com.moviecatalogue.media.v1.CreateMovieArtUploadUrlRequest
import com.moviecatalogue.media.v1.MediaServiceGrpc
import org.springframework.graphql.data.method.annotation.Argument
import org.springframework.graphql.data.method.annotation.MutationMapping
import org.springframework.stereotype.Controller

@Controller
class MediaController(
    private val mediaStub: MediaServiceGrpc.MediaServiceBlockingStub,
) {
    @MutationMapping
    fun createMovieArtUploadUrl(@Argument contentType: String): MovieArtUploadDto =
        mediaStub.createMovieArtUploadUrl(
            CreateMovieArtUploadUrlRequest.newBuilder()
                .setContentType(contentType)
                .build(),
        ).toDto()
}