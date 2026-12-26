package com.moviecatalogue.api_gateway.fakes

import com.google.protobuf.Timestamp
import com.moviecatalogue.catalogue.v1.Genre
import com.moviecatalogue.catalogue.v1.Movie
import com.moviecatalogue.catalogue.v1.MovieCredit
import com.moviecatalogue.catalogue.v1.MovieCreditRole
import com.moviecatalogue.catalogue.v1.MovieStatus
import com.moviecatalogue.catalogue.v1.Person

object TestData {
    private val timestamp: Timestamp =
        Timestamp.newBuilder().setSeconds(1_700_000_000).setNanos(500_000_000).build()

    fun genre(id: String, name: String): Genre =
        Genre.newBuilder().setId(id).setName(name).build()

    fun movie(
        id: String,
        title: String,
        artId: String? = null,
        genres: List<Genre> = emptyList(),
    ): Movie {
        val builder = Movie.newBuilder()
            .setId(id)
            .setTitle(title)
            .setStatus(MovieStatus.MOVIE_STATUS_AIRING)
            .addAllGenres(genres)
            .setCreatedAt(timestamp)
            .setUpdatedAt(timestamp)
        artId?.let { builder.setMovieArtId(it) }
        return builder.build()
    }

    fun person(
        id: String,
        name: String,
        birthDate: String? = null,
        description: String? = null,
    ): Person {
        val builder = Person.newBuilder().setId(id).setName(name)
        birthDate?.let { builder.setBirthDate(it) }
        description?.let { builder.setDescription(it) }
        return builder.build()
    }

    fun credit(
        id: String,
        movieId: String,
        personId: String,
        role: MovieCreditRole,
        characterName: String? = null,
        person: Person? = null,
        movie: Movie? = null,
    ): MovieCredit {
        val builder = MovieCredit.newBuilder()
            .setId(id)
            .setMovieId(movieId)
            .setPersonId(personId)
            .setRole(role)
        characterName?.let { builder.setCharacterName(it) }
        person?.let { builder.setPerson(it) }
        movie?.let { builder.setMovie(it) }
        return builder.build()
    }
}