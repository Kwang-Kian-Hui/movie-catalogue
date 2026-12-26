package com.moviecatalogue.catalogue_service.service

import com.moviecatalogue.catalogue_service.entity.Genre
import com.moviecatalogue.catalogue_service.entity.Movie
import com.moviecatalogue.catalogue_service.entity.MovieStatus
import com.moviecatalogue.catalogue_service.exception.InvalidInputException
import com.moviecatalogue.catalogue_service.exception.NotFoundException
import com.moviecatalogue.catalogue_service.model.MovieInput
import com.moviecatalogue.catalogue_service.model.MovieListQuery
import com.moviecatalogue.catalogue_service.model.MovieSortField
import com.moviecatalogue.catalogue_service.model.PageResult
import com.moviecatalogue.catalogue_service.model.SortDirection
import com.moviecatalogue.catalogue_service.repository.GenreRepository
import com.moviecatalogue.catalogue_service.repository.MovieRepository
import org.hibernate.Hibernate
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Sort
import org.springframework.data.jpa.domain.Specification
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.LocalDate
import java.time.Clock
import java.time.format.DateTimeParseException
import java.util.UUID

@Service
class MovieService(
    private val movieRepository: MovieRepository,
    private val genreRepository: GenreRepository,
    private val clock: Clock,
) {
    companion object {
        const val MAX_TITLE_LENGTH = 255
        const val MAX_DESCRIPTION_LENGTH = 5000
        const val DEFAULT_PAGE_SIZE = 10
        const val MAX_PAGE_SIZE = 100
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

    @Transactional(readOnly = true)
    fun listMovies(query: MovieListQuery): PageResult<Movie> {
        if (query.page < 0) throw InvalidInputException("page must not be negative")
        if (query.size < 0) throw InvalidInputException("size must not be negative")
        val size = if (query.size == 0) DEFAULT_PAGE_SIZE else minOf(query.size, MAX_PAGE_SIZE)

        var spec: Specification<Movie> = Specification { _, _, cb -> cb.conjunction() }
        query.genreId?.let { spec = spec.and(hasGenre(parseUuid(it, "genre_id"))) }
        query.status?.let { spec = spec.and(hasStatus(it)) }

        val page = movieRepository.findAll(spec, PageRequest.of(query.page, size, sortFor(query)))

        page.content.forEach { Hibernate.initialize(it.genres) }
        return PageResult(page.content, query.page, size, page.totalElements, page.totalPages)
    }

    @Transactional
    fun updateMovie(id: String, input: MovieInput): Movie {
        val movieId = parseUuid(id, "id")
        val valid = validate(input)

        val movie = movieRepository.findWithGenresById(movieId)
            ?: throw NotFoundException("movie not found: $id")

        movie.title = valid.title
        movie.description = valid.description
        movie.status = input.status
        movie.duration = valid.duration
        movie.movieArtId = valid.movieArtId
        movie.releaseDate = valid.releaseDate
        movie.genres.clear()
        movie.genres.addAll(valid.genres)
        movie.updatedAt = clock.instant()

        return movieRepository.saveAndFlush(movie)
    }
    
    @Transactional
    fun deleteMovie(id: String): UUID? {
        val movie = movieRepository.findById(parseUuid(id, "id"))
            .orElseThrow { NotFoundException("movie not found: $id") }
        val movieArtId = movie.movieArtId

        movieRepository.delete(movie)
        movieRepository.flush()
        return movieArtId
    }

    // =============== HELPER FUNCTION ===============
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

    private fun hasGenre(genreId: UUID) = Specification<Movie> { root, _, cb ->
        cb.equal(root.join<Movie, Genre>("genres").get<UUID>("id"), genreId)
    }

    private fun hasStatus(status: MovieStatus) = Specification<Movie> { root, _, cb ->
        cb.equal(root.get<MovieStatus>("status"), status)
    }

    private fun sortFor(query: MovieListQuery): Sort {
        val property = when (query.sortField) {
            MovieSortField.RELEASE_DATE -> "releaseDate"
            MovieSortField.TITLE -> "title"
            MovieSortField.CREATED_AT -> "createdAt"
        }
        val order =
            if (query.sortDirection == SortDirection.ASC) Sort.Order.asc(property) else Sort.Order.desc(property)
        val configured = when (query.sortField) {
            MovieSortField.TITLE -> order.ignoreCase()
            MovieSortField.RELEASE_DATE -> order.nullsLast()
            MovieSortField.CREATED_AT -> order
        }
        return Sort.by(configured, Sort.Order.asc("id"))
    }
}