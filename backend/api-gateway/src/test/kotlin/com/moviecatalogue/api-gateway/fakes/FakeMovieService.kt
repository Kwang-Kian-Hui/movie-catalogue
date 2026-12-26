package com.moviecatalogue.api_gateway.fakes

import com.moviecatalogue.catalogue.v1.CreateMovieRequest
import com.moviecatalogue.catalogue.v1.CreateMovieResponse
import com.moviecatalogue.catalogue.v1.DeleteMovieRequest
import com.moviecatalogue.catalogue.v1.DeleteMovieResponse
import com.moviecatalogue.catalogue.v1.Genre
import com.moviecatalogue.catalogue.v1.GetMovieRequest
import com.moviecatalogue.catalogue.v1.GetMovieResponse
import com.moviecatalogue.catalogue.v1.ListGenresRequest
import com.moviecatalogue.catalogue.v1.ListGenresResponse
import com.moviecatalogue.catalogue.v1.ListMoviesRequest
import com.moviecatalogue.catalogue.v1.ListMoviesResponse
import com.moviecatalogue.catalogue.v1.Movie
import com.moviecatalogue.catalogue.v1.MovieServiceGrpc
import com.moviecatalogue.catalogue.v1.UpdateMovieRequest
import com.moviecatalogue.catalogue.v1.UpdateMovieResponse
import io.grpc.Status
import io.grpc.stub.StreamObserver

class FakeMovieService : MovieServiceGrpc.MovieServiceImplBase() {
    var genres: List<Genre> = emptyList()
    var movies: Map<String, Movie> = emptyMap()
    var listMoviesResponse: ListMoviesResponse = ListMoviesResponse.getDefaultInstance()
    var lastListMoviesRequest: ListMoviesRequest? = null

    var createFailWith: Status? = null
    var lastCreateRequest: CreateMovieRequest? = null
    var lastUpdateRequest: UpdateMovieRequest? = null

    fun reset() {
        genres = emptyList()
        movies = emptyMap()
        listMoviesResponse = ListMoviesResponse.getDefaultInstance()
        lastListMoviesRequest = null
        createFailWith = null
        lastCreateRequest = null
        lastUpdateRequest = null
    }

    override fun listGenres(request: ListGenresRequest, observer: StreamObserver<ListGenresResponse>) {
        observer.onNext(ListGenresResponse.newBuilder().addAllGenres(genres).build())
        observer.onCompleted()
    }

    override fun getMovie(request: GetMovieRequest, observer: StreamObserver<GetMovieResponse>) {
        val movie = movies[request.id]
        if (movie == null) {
            observer.onError(Status.NOT_FOUND.withDescription("movie not found").asRuntimeException())
            return
        }
        observer.onNext(GetMovieResponse.newBuilder().setMovie(movie).build())
        observer.onCompleted()
    }

    override fun listMovies(request: ListMoviesRequest, observer: StreamObserver<ListMoviesResponse>) {
        lastListMoviesRequest = request
        observer.onNext(listMoviesResponse)
        observer.onCompleted()
    }

    override fun createMovie(request: CreateMovieRequest, observer: StreamObserver<CreateMovieResponse>) {
        lastCreateRequest = request
        val failure = createFailWith
        if (failure != null) {
            observer.onError(failure.asRuntimeException())
            return
        }
        val movie = echo("new-1", request.title, request.status, request.hasMovieArtId(), request.movieArtId)
        movies = movies + (movie.id to movie)
        observer.onNext(CreateMovieResponse.newBuilder().setMovie(movie).build())
        observer.onCompleted()
    }

    override fun updateMovie(request: UpdateMovieRequest, observer: StreamObserver<UpdateMovieResponse>) {
        lastUpdateRequest = request
        if (request.id !in movies) {
            observer.onError(Status.NOT_FOUND.withDescription("movie not found").asRuntimeException())
            return
        }
        val movie = echo(request.id, request.title, request.status, request.hasMovieArtId(), request.movieArtId)
        movies = movies + (movie.id to movie)
        observer.onNext(UpdateMovieResponse.newBuilder().setMovie(movie).build())
        observer.onCompleted()
    }

    override fun deleteMovie(request: DeleteMovieRequest, observer: StreamObserver<DeleteMovieResponse>) {
        val movie = movies[request.id]
        if (movie == null) {
            observer.onError(Status.NOT_FOUND.withDescription("movie not found").asRuntimeException())
            return
        }
        movies = movies - request.id
        val response = DeleteMovieResponse.newBuilder()
        if (movie.hasMovieArtId()) response.setMovieArtId(movie.movieArtId)
        observer.onNext(response.build())
        observer.onCompleted()
    }

    private fun echo(
        id: String,
        title: String,
        status: com.moviecatalogue.catalogue.v1.MovieStatus,
        hasArt: Boolean,
        artId: String,
    ): Movie =
        TestData.movie(id, title, artId = if (hasArt) artId else null)
            .toBuilder()
            .setStatus(status)
            .build()
}