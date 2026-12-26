package com.moviecatalogue.catalogue_service.service

import com.moviecatalogue.catalogue_service.entity.Genre
import com.moviecatalogue.catalogue_service.entity.Movie
import com.moviecatalogue.catalogue_service.entity.MovieStatus
import com.moviecatalogue.catalogue_service.exception.InvalidInputException
import com.moviecatalogue.catalogue_service.exception.NotFoundException
import com.moviecatalogue.catalogue_service.model.MovieInput
import com.moviecatalogue.catalogue_service.repository.GenreRepository
import com.moviecatalogue.catalogue_service.repository.MovieRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.LocalDate
import java.time.format.DateTimeParseException
import java.util.UUID

@Service
class MovieService(
    private val movieRepository: MovieRepository,
    private val genreRepository: GenreRepository,
) {
    companion object {
        const val MAX_TITLE_LENGTH = 255
        const val MAX_DESCRIPTION_LENGTH = 5000
    }

    private data class ValidMovie(
        val title: String,
        val description: String?,
        val duration: Int?,
        val movieArtId: UUID?,
        val releaseDate: LocalDate?,
        val genres: List<Genre>,
    )

    @Transactional
    fun createMovie(input: MovieInput): Movie {
        val valid = validate(input)
        val movie = Movie(
            title = valid.title,
            description = valid.description,
            status = input.status,
            duration = valid.duration,
            movieArtId = valid.movieArtId,
            releaseDate = valid.releaseDate,
        )
        movie.genres.addAll(valid.genres)
        return movieRepository.save(movie)
    }

    @Transactional(readOnly = true)
    fun getMovie(id: String): Movie =
        movieRepository.findWithGenresById(parseUuid(id, "id"))
            ?: throw NotFoundException("movie not found: $id")

    private fun validate(input: MovieInput): ValidMovie {
        val title = input.title.trim()
        if (title.isEmpty()) throw InvalidInputException("title must not be blank")
        if (title.length > MAX_TITLE_LENGTH) {
            throw InvalidInputException("title must be at most $MAX_TITLE_LENGTH characters")
        }

        val description = input.description?.trim()?.takeIf { it.isNotEmpty() }
        if (description != null && description.length > MAX_DESCRIPTION_LENGTH) {
            throw InvalidInputException("description must be at most $MAX_DESCRIPTION_LENGTH characters")
        }

        if (input.duration != null && input.duration <= 0) {
            throw InvalidInputException("duration must be greater than 0")
        }

        val releaseDate = input.releaseDate?.let {
            try {
                LocalDate.parse(it)
            } catch (e: DateTimeParseException) {
                throw InvalidInputException("release_date must be in yyyy-MM-dd format")
            }
        }

        return ValidMovie(
            title = title,
            description = description,
            duration = input.duration,
            movieArtId = input.movieArtId?.let { parseUuid(it, "movie_art_id") },
            releaseDate = releaseDate,
            genres = resolveGenres(input.genreIds),
        )
    }

    private fun resolveGenres(genreIds: List<String>): List<Genre> {
        val ids = genreIds.map { parseUuid(it, "genre_ids") }.distinct()
        if (ids.isEmpty()) return emptyList()

        val genres = genreRepository.findAllById(ids)
        val unknown = ids - genres.map { it.id }.toSet()
        if (unknown.isNotEmpty()) throw InvalidInputException("unknown genre ids: $unknown")
        return genres
    }

    private fun parseUuid(value: String, field: String): UUID =
        try {
            UUID.fromString(value)
        } catch (e: IllegalArgumentException) {
            throw InvalidInputException("$field is not a valid id: $value")
        }
}