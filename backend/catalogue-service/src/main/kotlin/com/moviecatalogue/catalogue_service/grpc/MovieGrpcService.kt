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
import com.moviecatalogue.catalogue.v1.UpdateMovieRequest
import com.moviecatalogue.catalogue.v1.UpdateMovieResponse
import com.moviecatalogue.catalogue.v1.DeleteMovieRequest
import com.moviecatalogue.catalogue.v1.DeleteMovieResponse
import com.moviecatalogue.catalogue.v1.Genre as GenreProto
import com.moviecatalogue.catalogue_service.entity.MovieStatus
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
        CreateMovieResponse.newBuilder()
            .setMovie(movieService.createMovie(request.toInput()).toProto())
            .build()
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
    
    override fun updateMovie(
        request: UpdateMovieRequest,
        observer: StreamObserver<UpdateMovieResponse>,
    ) = reply(observer) {
        UpdateMovieResponse.newBuilder()
            .setMovie(movieService.updateMovie(request.id, request.toInput()).toProto())
            .build()
    }
    
    override fun deleteMovie(
        request: DeleteMovieRequest,
        observer: StreamObserver<DeleteMovieResponse>,
    ) = reply(observer) {
        val movieArtId = movieService.deleteMovie(request.id)
        DeleteMovieResponse.newBuilder()
            .apply { movieArtId?.let { setMovieArtId(it.toString()) } }
            .build()
    }
}