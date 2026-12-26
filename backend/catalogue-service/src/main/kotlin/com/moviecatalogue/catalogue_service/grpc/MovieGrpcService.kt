package com.moviecatalogue.catalogue_service.grpc

import com.moviecatalogue.catalogue.v1.ListGenresRequest
import com.moviecatalogue.catalogue.v1.ListGenresResponse
import com.moviecatalogue.catalogue.v1.ListMoviesRequest
import com.moviecatalogue.catalogue.v1.ListMoviesResponse
import com.moviecatalogue.catalogue.v1.CreateMovieRequest
import com.moviecatalogue.catalogue.v1.CreateMovieResponse
import com.moviecatalogue.catalogue.v1.GetMovieRequest
import com.moviecatalogue.catalogue.v1.GetMovieResponse
import com.moviecatalogue.catalogue.v1.MovieServiceGrpc
import com.moviecatalogue.catalogue.v1.Genre as GenreProto
import com.moviecatalogue.catalogue_service.entity.MovieStatus
import com.moviecatalogue.catalogue_service.model.MovieInput
import com.moviecatalogue.catalogue_service.model.MovieListQuery
import com.moviecatalogue.catalogue_service.service.GenreService
import com.moviecatalogue.catalogue_service.service.MovieService
import io.grpc.stub.StreamObserver
import org.springframework.grpc.server.service.GrpcService

@GrpcService
class MovieGrpcService(
    private val movieService: MovieService,
    private val genreService: GenreService,
) : MovieServiceGrpc.MovieServiceImplBase() {

    override fun listGenres(
        request: ListGenresRequest,
        observer: StreamObserver<ListGenresResponse>,
    ) = reply(observer) {
        ListGenresResponse.newBuilder()
            .addAllGenres(
                genreService.listGenres().map {
                    it.toProto()
                },
            )
            .build()
    }

    override fun createMovie(
        request: CreateMovieRequest,
        observer: StreamObserver<CreateMovieResponse>,
    ) = reply(observer) {
        val movie = movieService.createMovie(
            MovieInput(
                title = request.title,
                description = if (request.hasDescription()) request.description else null,
                status = request.status.toDomain(),
                duration = if (request.hasDuration()) request.duration else null,
                movieArtId = if (request.hasMovieArtId()) request.movieArtId else null,
                releaseDate = if (request.hasReleaseDate()) request.releaseDate else null,
                genreIds = request.genreIdsList,
            ),
        )
        CreateMovieResponse.newBuilder().setMovie(movie.toProto()).build()
    }

    override fun getMovie(
        request: GetMovieRequest,
        observer: StreamObserver<GetMovieResponse>,
    ) = reply(observer) {
        GetMovieResponse.newBuilder()
            .setMovie(movieService.getMovie(request.id).toProto())
            .build()
    }

    override fun listMovies(
        request: ListMoviesRequest,
        observer: StreamObserver<ListMoviesResponse>,
    ) = reply(observer) {
        val result = movieService.listMovies(
            MovieListQuery(
                page = request.page.page,
                size = request.page.size,
                sortField = request.sortField.toDomain(),
                sortDirection = request.sortDirection.toDomain(),
                genreId = if (request.hasGenreId()) request.genreId else null,
                status = if (request.hasStatus()) request.status.toDomain() else null,
            ),
        )
        ListMoviesResponse.newBuilder()
            .addAllMovies(result.items.map { it.toProto() })
            .setPageInfo(result.toPageInfo())
            .build()
    }
}