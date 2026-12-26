package com.moviecatalogue.api_gateway.fakes

import com.moviecatalogue.catalogue.v1.Genre
import com.moviecatalogue.catalogue.v1.GetMovieRequest
import com.moviecatalogue.catalogue.v1.GetMovieResponse
import com.moviecatalogue.catalogue.v1.ListGenresRequest
import com.moviecatalogue.catalogue.v1.ListGenresResponse
import com.moviecatalogue.catalogue.v1.ListMoviesRequest
import com.moviecatalogue.catalogue.v1.ListMoviesResponse
import com.moviecatalogue.catalogue.v1.Movie
import com.moviecatalogue.catalogue.v1.MovieServiceGrpc
import io.grpc.Status
import io.grpc.stub.StreamObserver

class FakeMovieService : MovieServiceGrpc.MovieServiceImplBase() {
    var genres: List<Genre> = emptyList()
    var movies: Map<String, Movie> = emptyMap()
    var listMoviesResponse: ListMoviesResponse = ListMoviesResponse.getDefaultInstance()
    var lastListMoviesRequest: ListMoviesRequest? = null

    fun reset() {
        genres = emptyList()
        movies = emptyMap()
        listMoviesResponse = ListMoviesResponse.getDefaultInstance()
        lastListMoviesRequest = null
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
}