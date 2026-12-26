package com.moviecatalogue.api_gateway.controller

import com.moviecatalogue.api_gateway.mapper.toDto
import com.moviecatalogue.api_gateway.mapper.toProto
import com.moviecatalogue.api_gateway.model.GenreDto
import com.moviecatalogue.api_gateway.model.MovieDto
import com.moviecatalogue.api_gateway.model.MovieInputDto
import com.moviecatalogue.api_gateway.model.MoviePageDto
import com.moviecatalogue.api_gateway.model.MovieSortField
import com.moviecatalogue.api_gateway.model.MovieStatus
import com.moviecatalogue.api_gateway.model.SortDirection
import com.moviecatalogue.api_gateway.service.MovieService
import com.moviecatalogue.catalogue.v1.GetMovieRequest
import com.moviecatalogue.catalogue.v1.ListGenresRequest
import com.moviecatalogue.catalogue.v1.ListMoviesRequest
import com.moviecatalogue.catalogue.v1.MovieServiceGrpc
import com.moviecatalogue.catalogue.v1.PageRequest
import com.moviecatalogue.media.v1.GetMovieArtDownloadUrlRequest
import com.moviecatalogue.media.v1.MediaServiceGrpc
import org.springframework.graphql.data.method.annotation.Argument
import org.springframework.graphql.data.method.annotation.MutationMapping
import org.springframework.graphql.data.method.annotation.QueryMapping
import org.springframework.graphql.data.method.annotation.SchemaMapping
import org.springframework.stereotype.Controller

@Controller
class MovieController(
    private val movieStub: MovieServiceGrpc.MovieServiceBlockingStub,
    private val mediaStub: MediaServiceGrpc.MediaServiceBlockingStub,
    private val service: MovieService,
) {
    @QueryMapping
    fun genres(): List<GenreDto> =
        movieStub.listGenres(ListGenresRequest.getDefaultInstance())
            .genresList
            .map { it.toDto() }

    @QueryMapping
    fun movie(@Argument id: String): MovieDto =
        movieStub.getMovie(GetMovieRequest.newBuilder().setId(id).build())
            .movie
            .toDto()

    @QueryMapping
    fun movies(
        @Argument page: Int,
        @Argument size: Int?,
        @Argument sortField: MovieSortField,
        @Argument sortDirection: SortDirection,
        @Argument genreId: String?,
        @Argument status: MovieStatus?,
    ): MoviePageDto {
        val request = ListMoviesRequest.newBuilder()
            .setPage(PageRequest.newBuilder().setPage(page).setSize(size ?: 0))
            .setSortField(sortField.toProto())
            .setSortDirection(sortDirection.toProto())

        genreId?.let { request.setGenreId(it) }
        status?.let { request.setStatus(it.toProto()) }

        return movieStub.listMovies(request.build()).toDto()
    }

    @SchemaMapping(typeName = "Movie", field = "artUrl")
    fun artUrl(movie: MovieDto): String? {
        val artId = movie.movieArtId ?: return null
        return mediaStub
            .getMovieArtDownloadUrl(GetMovieArtDownloadUrlRequest.newBuilder().setMovieArtId(artId).build())
            .url
    }

    @MutationMapping
    fun createMovie(@Argument input: MovieInputDto): MovieDto =
        service.createMovie(input)

    @MutationMapping
    fun updateMovie(@Argument id: String, @Argument input: MovieInputDto): MovieDto =
        service.updateMovie(id, input)

    @MutationMapping
    fun deleteMovie(@Argument id: String): String =
        service.deleteMovie(id)
}