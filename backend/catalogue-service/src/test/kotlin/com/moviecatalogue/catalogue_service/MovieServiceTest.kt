package com.moviecatalogue.catalogue_service

import com.moviecatalogue.catalogue_service.entity.MovieStatus
import com.moviecatalogue.catalogue_service.exception.InvalidInputException
import com.moviecatalogue.catalogue_service.exception.NotFoundException
import com.moviecatalogue.catalogue_service.repository.GenreRepository
import com.moviecatalogue.catalogue_service.model.MovieInput
import com.moviecatalogue.catalogue_service.service.MovieService
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.transaction.annotation.Transactional
import java.time.LocalDate
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

@Transactional
class MovieServiceTest(
    @Autowired private val movieService: MovieService,
    @Autowired private val genreRepository: GenreRepository,
) : PostgresIntegrationTest() {

    private fun input(
        title: String = "Inception",
        description: String? = null,
        duration: Int? = 148,
        movieArtId: String? = null,
        releaseDate: String? = null,
        genreIds: List<String> = emptyList(),
    ) = MovieInput(title, description, MovieStatus.ENDED, duration, movieArtId, releaseDate, genreIds)

    private fun genreId(name: String) = genreRepository.findAll().first { it.name == name }.id.toString()

    @Nested
    inner class CreateMovie {
        @Test
        fun `should save a movie with its fields and genres`() {
            val movie = movieService.createMovie(
                input(
                    description = "A thief enters dreams",
                    releaseDate = "2010-07-16",
                    genreIds = listOf(genreId("Science Fiction"), genreId("Thriller")),
                ),
            )

            assertEquals("Inception", movie.title)
            assertEquals("A thief enters dreams", movie.description)
            assertEquals(148, movie.duration)
            assertEquals(LocalDate.of(2010, 7, 16), movie.releaseDate)
            assertEquals(setOf("Science Fiction", "Thriller"), movie.genres.map { it.name }.toSet())
        }

        @Test
        fun `should trim the title and turn a blank description into null`() {
            val movie = movieService.createMovie(input(title = "  Inception  ", description = "   "))

            assertEquals("Inception", movie.title)
            assertNull(movie.description)
        }

        @Test
        fun `should accept a movie with no duration, date, art or genres`() {
            val movie = movieService.createMovie(input(duration = null))

            assertNull(movie.duration)
            assertNull(movie.releaseDate)
            assertNull(movie.movieArtId)
            assertEquals(0, movie.genres.size)
        }

        @Test
        fun `should ignore duplicate genre ids`() {
            val drama = genreId("Drama")

            val movie = movieService.createMovie(input(genreIds = listOf(drama, drama)))

            assertEquals(1, movie.genres.size)
        }

        @Test
        fun `should reject a blank title`() {
            assertFailsWith<InvalidInputException> { movieService.createMovie(input(title = "   ")) }
        }

        @Test
        fun `should reject a title longer than the limit`() {
            val tooLong = "a".repeat(MovieService.MAX_TITLE_LENGTH + 1)

            assertFailsWith<InvalidInputException> { movieService.createMovie(input(title = tooLong)) }
        }

        @Test
        fun `should reject a zero or negative duration`() {
            assertFailsWith<InvalidInputException> { movieService.createMovie(input(duration = 0)) }
            assertFailsWith<InvalidInputException> { movieService.createMovie(input(duration = -5)) }
        }

        @Test
        fun `should reject a release date in the wrong format`() {
            assertFailsWith<InvalidInputException> { movieService.createMovie(input(releaseDate = "16/07/2010")) }
            assertFailsWith<InvalidInputException> { movieService.createMovie(input(releaseDate = "2010-02-30")) }
        }

        @Test
        fun `should reject a movie art id that is not a uuid`() {
            assertFailsWith<InvalidInputException> { movieService.createMovie(input(movieArtId = "not-a-uuid")) }
        }

        @Test
        fun `should reject a genre id that is not a uuid`() {
            assertFailsWith<InvalidInputException> { movieService.createMovie(input(genreIds = listOf("abc"))) }
        }

        @Test
        fun `should reject a genre id that does not exist`() {
            val unknown = UUID.randomUUID().toString()

            assertFailsWith<InvalidInputException> { movieService.createMovie(input(genreIds = listOf(unknown))) }
        }
    }

    @Nested
    inner class GetMovie {
        @Test
        fun `should return a saved movie with its genres`() {
            val created = movieService.createMovie(input(genreIds = listOf(genreId("Drama"))))

            val loaded = movieService.getMovie(created.id.toString())

            assertEquals("Inception", loaded.title)
            assertEquals(setOf("Drama"), loaded.genres.map { it.name }.toSet())
        }

        @Test
        fun `should throw not found for an id that does not exist`() {
            assertFailsWith<NotFoundException> { movieService.getMovie(UUID.randomUUID().toString()) }
        }

        @Test
        fun `should reject an id that is not a uuid`() {
            assertFailsWith<InvalidInputException> { movieService.getMovie("abc") }
        }
    }
}