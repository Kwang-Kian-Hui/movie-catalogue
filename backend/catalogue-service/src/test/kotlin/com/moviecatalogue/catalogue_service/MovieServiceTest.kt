package com.moviecatalogue.catalogue_service

import com.moviecatalogue.catalogue_service.entity.Movie
import com.moviecatalogue.catalogue_service.entity.MovieCredit
import com.moviecatalogue.catalogue_service.entity.MovieCreditRole
import com.moviecatalogue.catalogue_service.entity.MovieStatus
import com.moviecatalogue.catalogue_service.entity.Person
import com.moviecatalogue.catalogue_service.exception.InvalidInputException
import com.moviecatalogue.catalogue_service.exception.NotFoundException
import com.moviecatalogue.catalogue_service.helper.Paging
import com.moviecatalogue.catalogue_service.repository.GenreRepository
import com.moviecatalogue.catalogue_service.repository.MovieCreditRepository
import com.moviecatalogue.catalogue_service.repository.PersonRepository
import com.moviecatalogue.catalogue_service.model.MovieInput
import com.moviecatalogue.catalogue_service.model.MovieListQuery
import com.moviecatalogue.catalogue_service.model.MovieSortField
import com.moviecatalogue.catalogue_service.model.PageResult
import com.moviecatalogue.catalogue_service.model.SortDirection
import com.moviecatalogue.catalogue_service.service.MovieService
import jakarta.persistence.EntityManager
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.transaction.annotation.Transactional
import java.time.LocalDate
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

@Transactional
class MovieServiceTest(
    @Autowired private val movieService: MovieService,
    @Autowired private val genreRepository: GenreRepository,
    @Autowired private val personRepository: PersonRepository,
    @Autowired private val creditRepository: MovieCreditRepository,
    @Autowired private val entityManager: EntityManager,
) : PostgresIntegrationTest() {

    private fun input(
        title: String = "Inception",
        description: String? = null,
        status: MovieStatus = MovieStatus.ENDED,
        duration: Int? = 148,
        movieArtId: String? = null,
        releaseDate: String? = null,
        genreIds: List<String> = emptyList(),
    ) = MovieInput(title, description, status, duration, movieArtId, releaseDate, genreIds)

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

    @Nested
    inner class ListMovies {
        private fun query(
            page: Int = 0,
            size: Int = 10,
            sortField: MovieSortField = MovieSortField.TITLE,
            sortDirection: SortDirection = SortDirection.ASC,
            genreId: String? = null,
            status: MovieStatus? = null,
        ) = MovieListQuery(page, size, sortField, sortDirection, genreId, status)

        private fun PageResult<Movie>.titles() = items.map { it.title }

        @Test
        fun `should use the default page size when none is given`() {
            repeat(12) { movieService.createMovie(input(title = "Movie $it")) }

            val result = movieService.listMovies(query(size = 0))

            assertEquals(Paging.DEFAULT_PAGE_SIZE, result.size)
            assertEquals(10, result.items.size)
            assertEquals(12L, result.totalItems)
            assertEquals(2, result.totalPages)
        }

        @Test
        fun `should return the remaining movies on the last page`() {
            repeat(12) { movieService.createMovie(input(title = "Movie $it")) }

            val result = movieService.listMovies(query(page = 1, size = 10))

            assertEquals(2, result.items.size)
            assertEquals(1, result.page)
        }

        @Test
        fun `should cap the page size at the maximum`() {
            val result = movieService.listMovies(query(size = 1000))

            assertEquals(Paging.MAX_PAGE_SIZE, result.size)
        }

        @Test
        fun `should return an empty page when there are no movies`() {
            val result = movieService.listMovies(query())

            assertTrue(result.items.isEmpty())
            assertEquals(0L, result.totalItems)
            assertEquals(0, result.totalPages)
        }

        @Test
        fun `should reject a negative page or size`() {
            assertFailsWith<InvalidInputException> { movieService.listMovies(query(page = -1)) }
            assertFailsWith<InvalidInputException> { movieService.listMovies(query(size = -1)) }
        }

        @Test
        fun `should sort by title ignoring case in both directions`() {
            listOf("banana", "Apple", "cherry").forEach { movieService.createMovie(input(title = it)) }

            assertEquals(
                listOf("Apple", "banana", "cherry"),
                movieService.listMovies(query(sortDirection = SortDirection.ASC)).titles()
            )
            assertEquals(
                listOf("cherry", "banana", "Apple"),
                movieService.listMovies(query(sortDirection = SortDirection.DESC)).titles()
            )
        }

        @Test
        fun `should put movies without a release date last in either direction`() {
            movieService.createMovie(input(title = "Older", releaseDate = "2020-01-01"))
            movieService.createMovie(input(title = "Newer", releaseDate = "2024-01-01"))
            movieService.createMovie(input(title = "Undated", releaseDate = null))

            val newestFirst = movieService.listMovies(
                query(
                    sortField = MovieSortField.RELEASE_DATE,
                    sortDirection = SortDirection.DESC
                )
            )
            val oldestFirst = movieService.listMovies(
                query(
                    sortField = MovieSortField.RELEASE_DATE,
                    sortDirection = SortDirection.ASC
                )
            )

            assertEquals(listOf("Newer", "Older", "Undated"), newestFirst.titles())
            assertEquals(listOf("Older", "Newer", "Undated"), oldestFirst.titles())
        }

        @Test
        fun `should filter by genre`() {
            movieService.createMovie(input(title = "Drama Movie", genreIds = listOf(genreId("Drama"))))
            movieService.createMovie(input(title = "Comedy Movie", genreIds = listOf(genreId("Comedy"))))

            val result = movieService.listMovies(query(genreId = genreId("Drama")))

            assertEquals(listOf("Drama Movie"), result.titles())
            assertEquals(1L, result.totalItems)
        }

        @Test
        fun `should return a movie with several genres once and with all of them`() {
            movieService.createMovie(input(title = "Both", genreIds = listOf(genreId("Drama"), genreId("Comedy"))))

            val result = movieService.listMovies(query(genreId = genreId("Drama")))

            assertEquals(1, result.items.size)
            assertEquals(setOf("Drama", "Comedy"), result.items.single().genres.map { it.name }.toSet())
        }

        @Test
        fun `should filter by status`() {
            movieService.createMovie(input(title = "Done", status = MovieStatus.ENDED))
            movieService.createMovie(input(title = "Soon", status = MovieStatus.COMING_SOON))

            val result = movieService.listMovies(query(status = MovieStatus.COMING_SOON))

            assertEquals(listOf("Soon"), result.titles())
        }

        @Test
        fun `should combine the genre and status filters`() {
            val drama = genreId("Drama")
            movieService.createMovie(input(title = "Match", status = MovieStatus.ENDED, genreIds = listOf(drama)))
            movieService.createMovie(
                input(
                    title = "Wrong status",
                    status = MovieStatus.AIRING,
                    genreIds = listOf(drama)
                )
            )
            movieService.createMovie(
                input(
                    title = "Wrong genre",
                    status = MovieStatus.ENDED,
                    genreIds = listOf(genreId("Comedy"))
                )
            )

            val result = movieService.listMovies(query(genreId = drama, status = MovieStatus.ENDED))

            assertEquals(listOf("Match"), result.titles())
        }

        @Test
        fun `should return an empty page for a genre that does not exist`() {
            movieService.createMovie(input())

            val result = movieService.listMovies(query(genreId = UUID.randomUUID().toString()))

            assertTrue(result.items.isEmpty())
            assertEquals(0L, result.totalItems)
        }

        @Test
        fun `should reject a genre id that is not a uuid`() {
            assertFailsWith<InvalidInputException> { movieService.listMovies(query(genreId = "abc")) }
        }
    }

    @Nested
    inner class UpdateMovie {

        @Test
        fun `should replace every field`() {
            val created = movieService.createMovie(
                input(description = "Old", releaseDate = "2010-07-16", genreIds = listOf(genreId("Drama"))),
            )

            val updated = movieService.updateMovie(
                created.id.toString(),
                input(
                    title = "Interstellar",
                    description = "New",
                    status = MovieStatus.AIRING,
                    duration = 169,
                    releaseDate = "2014-11-07",
                    genreIds = listOf(genreId("Science Fiction")),
                ),
            )

            assertEquals("Interstellar", updated.title)
            assertEquals("New", updated.description)
            assertEquals(MovieStatus.AIRING, updated.status)
            assertEquals(169, updated.duration)
            assertEquals(LocalDate.of(2014, 11, 7), updated.releaseDate)
            assertEquals(setOf("Science Fiction"), updated.genres.map { it.name }.toSet())
        }

        @Test
        fun `should clear optional fields that are left out`() {
            val created = movieService.createMovie(
                input(
                    description = "Old",
                    releaseDate = "2010-07-16",
                    movieArtId = UUID.randomUUID().toString(),
                ),
            )

            val updated = movieService.updateMovie(
                created.id.toString(),
                input(description = null, duration = null, releaseDate = null, movieArtId = null),
            )

            assertNull(updated.description)
            assertNull(updated.duration)
            assertNull(updated.releaseDate)
            assertNull(updated.movieArtId)
        }

        @Test
        fun `should remove all genres when none are given`() {
            val created = movieService.createMovie(input(genreIds = listOf(genreId("Drama"))))

            val updated = movieService.updateMovie(created.id.toString(), input(genreIds = emptyList()))

            assertEquals(0, updated.genres.size)
        }

        @Test
        fun `should move updated at forward and keep created at`() {
            val created = movieService.createMovie(input())
            val createdAt = created.createdAt
            val before = created.updatedAt
            Thread.sleep(5) // make sure the clock has moved on

            val updated = movieService.updateMovie(created.id.toString(), input(title = "Renamed"))

            assertTrue(updated.updatedAt.isAfter(before))
            assertEquals(createdAt, updated.createdAt)
        }

        @Test
        fun `should leave the movie unchanged when validation fails`() {
            val created = movieService.createMovie(input(title = "Original"))

            assertFailsWith<InvalidInputException> {
                movieService.updateMovie(created.id.toString(), input(title = "Changed", duration = 0))
            }

            assertEquals("Original", movieService.getMovie(created.id.toString()).title)
        }

        @Test
        fun `should reject an unknown genre id`() {
            val created = movieService.createMovie(input())

            assertFailsWith<InvalidInputException> {
                movieService.updateMovie(created.id.toString(), input(genreIds = listOf(UUID.randomUUID().toString())))
            }
        }

        @Test
        fun `should throw not found for a movie that does not exist`() {
            assertFailsWith<NotFoundException> {
                movieService.updateMovie(UUID.randomUUID().toString(), input())
            }
        }

        @Test
        fun `should reject an id that is not a uuid`() {
            assertFailsWith<InvalidInputException> { movieService.updateMovie("abc", input()) }
        }
    }

    @Nested
    inner class DeleteMovie {

        @Test
        fun `should delete the movie and return its art id`() {
            val artId = UUID.randomUUID()
            val created = movieService.createMovie(input(movieArtId = artId.toString()))

            val returned = movieService.deleteMovie(created.id.toString())

            assertEquals(artId, returned)
            assertFailsWith<NotFoundException> { movieService.getMovie(created.id.toString()) }
        }

        @Test
        fun `should return no art id when the movie had none`() {
            val created = movieService.createMovie(input(movieArtId = null))

            assertNull(movieService.deleteMovie(created.id.toString()))
        }

        @Test
        fun `should keep the genres when a movie is deleted`() {
            val created = movieService.createMovie(input(genreIds = listOf(genreId("Drama"))))

            movieService.deleteMovie(created.id.toString())

            assertTrue(genreRepository.findAll().any { it.name == "Drama" })
        }

        @Test
        fun `should delete the credits but keep the person`() {
            val movie = movieService.createMovie(input())
            val person = personRepository.save(Person(name = "Leonardo DiCaprio"))
            creditRepository.saveAndFlush(MovieCredit(movie, person, MovieCreditRole.ACTOR, "Cobb"))
            entityManager.clear() // forget the in-memory credit so only the database cascade applies

            movieService.deleteMovie(movie.id.toString())

            assertTrue(creditRepository.findAll().none { it.movie.id == movie.id })
            assertTrue(personRepository.findById(person.id!!).isPresent)
        }

        @Test
        fun `should throw not found when the movie does not exist`() {
            assertFailsWith<NotFoundException> { movieService.deleteMovie(UUID.randomUUID().toString()) }
        }

        @Test
        fun `should throw not found when deleting the same movie twice`() {
            val created = movieService.createMovie(input())
            movieService.deleteMovie(created.id.toString())

            assertFailsWith<NotFoundException> { movieService.deleteMovie(created.id.toString()) }
        }

        @Test
        fun `should reject an id that is not a uuid`() {
            assertFailsWith<InvalidInputException> { movieService.deleteMovie("abc") }
        }
    }
}