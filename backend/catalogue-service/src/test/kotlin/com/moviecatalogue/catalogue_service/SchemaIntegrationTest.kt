package com.moviecatalogue.catalogue_service

import com.moviecatalogue.catalogue_service.entity.Genre
import com.moviecatalogue.catalogue_service.entity.Movie
import com.moviecatalogue.catalogue_service.entity.MovieCredit
import com.moviecatalogue.catalogue_service.entity.MovieCreditRole
import com.moviecatalogue.catalogue_service.entity.MovieStatus
import com.moviecatalogue.catalogue_service.entity.Person
import com.moviecatalogue.catalogue_service.repository.GenreRepository
import com.moviecatalogue.catalogue_service.repository.MovieCreditRepository
import com.moviecatalogue.catalogue_service.repository.MovieRepository
import com.moviecatalogue.catalogue_service.repository.PersonRepository
import jakarta.persistence.EntityManager
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@Transactional 
class SchemaIntegrationTest(
    @Autowired private val genreRepository: GenreRepository,
    @Autowired private val movieRepository: MovieRepository,
    @Autowired private val personRepository: PersonRepository,
    @Autowired private val creditRepository: MovieCreditRepository,
    @Autowired private val jdbc: JdbcTemplate,
    @Autowired private val entityManager: EntityManager,
) : PostgresIntegrationTest() {

    private fun newMovie(title: String = "Inception", duration: Int? = 148) = Movie(
        title = title,
        status = MovieStatus.ENDED,
        duration = duration,
    )

    private fun genre(name: String) = genreRepository.findAll().first { it.name == name }

    private fun count(sql: String, id: Any): Long =
        jdbc.queryForObject(sql, Long::class.javaObjectType, id)!!

    @Test
    fun `should seed the genre list`() {
        val names = genreRepository.findAll().map { it.name }

        assertTrue("Drama" in names)
        assertTrue("Science Fiction" in names)
    }

    @Test
    fun `should save a movie with genres and load them back`() {
        val saved = movieRepository.save(newMovie().apply { genres.add(genre("Drama")) })
        movieRepository.flush()
        entityManager.clear()

        val loaded = movieRepository.findById(saved.id!!).orElseThrow()

        assertEquals(setOf("Drama"), loaded.genres.map { it.name }.toSet())
    }

    @Test
    fun `should reject a movie with a zero duration`() {
        assertThrows<DataIntegrityViolationException> {
            movieRepository.saveAndFlush(newMovie(duration = 0))
        }
    }

    @Test
    fun `should reject a movie with a blank title`() {
        assertThrows<DataIntegrityViolationException> {
            movieRepository.saveAndFlush(newMovie(title = "   "))
        }
    }

    @Test
    fun `should reject a duplicate genre name`() {
        assertThrows<DataIntegrityViolationException> {
            genreRepository.saveAndFlush(Genre("Drama"))
        }
    }

    @Test
    fun `should remove join rows but keep the genre when a movie is deleted`() {
        val movie = movieRepository.saveAndFlush(newMovie().apply { genres.add(genre("Drama")) })

        movieRepository.delete(movie)
        movieRepository.flush()

        assertEquals(0L, count("select count(*) from movie_genre where movie_id = ?", movie.id!!))
        assertTrue(genreRepository.findAll().any { it.name == "Drama" })
    }

    @Test
    fun `should delete credits when their movie is deleted`() {
        val movie = movieRepository.save(newMovie())
        val person = personRepository.save(Person(name = "Leonardo DiCaprio"))
        creditRepository.saveAndFlush(MovieCredit(movie, person, MovieCreditRole.ACTOR, "Cobb"))

        entityManager.clear()
        
        movieRepository.deleteById(movie.id!!)
        movieRepository.flush()

        assertEquals(0L, count("select count(*) from movie_credit where person_id = ?", person.id!!))
    }

    @Test
    fun `should refuse to delete a person who still has credits`() {
        val movie = movieRepository.save(newMovie())
        val person = personRepository.save(Person(name = "Leonardo DiCaprio"))
        creditRepository.saveAndFlush(MovieCredit(movie, person, MovieCreditRole.ACTOR, "Cobb"))

        entityManager.clear()
        
        assertThrows<DataIntegrityViolationException> {
            personRepository.deleteById(person.id!!)
            personRepository.flush()
        }
    }

    @Test
    fun `should reject the same credit twice even when the character is null`() {
        val movie = movieRepository.save(newMovie())
        val person = personRepository.save(Person(name = "Christopher Nolan"))
        creditRepository.saveAndFlush(MovieCredit(movie, person, MovieCreditRole.DIRECTOR))

        assertThrows<DataIntegrityViolationException> {
            creditRepository.saveAndFlush(MovieCredit(movie, person, MovieCreditRole.DIRECTOR))
        }
    }

    @Test
    fun `should allow the same actor to play two different characters`() {
        val movie = movieRepository.save(newMovie())
        val person = personRepository.save(Person(name = "Actor"))
        creditRepository.saveAndFlush(MovieCredit(movie, person, MovieCreditRole.ACTOR, "Twin A"))

        creditRepository.saveAndFlush(MovieCredit(movie, person, MovieCreditRole.ACTOR, "Twin B"))

        assertEquals(2L, count("select count(*) from movie_credit where person_id = ?", person.id!!))
    }
}