package com.moviecatalogue.catalogue_service

import com.moviecatalogue.catalogue_service.entity.Movie
import com.moviecatalogue.catalogue_service.entity.MovieCreditRole
import com.moviecatalogue.catalogue_service.entity.MovieStatus
import com.moviecatalogue.catalogue_service.entity.Person
import com.moviecatalogue.catalogue_service.exception.AlreadyExistsException
import com.moviecatalogue.catalogue_service.exception.InvalidInputException
import com.moviecatalogue.catalogue_service.exception.NotFoundException
import com.moviecatalogue.catalogue_service.model.MovieCreditInput
import com.moviecatalogue.catalogue_service.repository.MovieRepository
import com.moviecatalogue.catalogue_service.repository.PersonRepository
import com.moviecatalogue.catalogue_service.service.MovieCreditService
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
class MovieCreditServiceTest(
    @Autowired private val creditService: MovieCreditService,
    @Autowired private val movieRepository: MovieRepository,
    @Autowired private val personRepository: PersonRepository,
) : PostgresIntegrationTest() {
    private fun movie(title: String = "Inception", releaseDate: LocalDate? = null) =
        movieRepository.save(
            Movie(title = title, status = MovieStatus.ENDED, duration = 100, releaseDate = releaseDate),
        )

    private fun person(name: String = "Leonardo DiCaprio") = personRepository.save(Person(name = name))

    private fun input(
        movie: Movie,
        person: Person,
        role: MovieCreditRole = MovieCreditRole.ACTOR,
        characterName: String? = "Cobb",
    ) = MovieCreditInput(movie.id.toString(), person.id.toString(), role, characterName)

    @Nested
    inner class AddCredit {
        @Test
        fun `should save an actor credit with a character`() {
            val credit = creditService.addCredit(input(movie(), person()))

            assertEquals(MovieCreditRole.ACTOR, credit.role)
            assertEquals("Cobb", credit.characterName)
        }

        @Test
        fun `should save a director credit with no character`() {
            val credit = creditService.addCredit(input(movie(), person(), MovieCreditRole.DIRECTOR, null))

            assertEquals(MovieCreditRole.DIRECTOR, credit.role)
            assertNull(credit.characterName)
        }

        @Test
        fun `should trim the character name and treat a blank one as none`() {
            val movie = movie()

            val trimmed = creditService.addCredit(input(movie, person("A"), characterName = "  Cobb  "))
            val blank = creditService.addCredit(input(movie, person("B"), characterName = "   "))

            assertEquals("Cobb", trimmed.characterName)
            assertNull(blank.characterName)
        }

        @Test
        fun `should allow a blank character name on a non actor`() {
            val credit = creditService.addCredit(input(movie(), person(), MovieCreditRole.WRITER, "   "))

            assertNull(credit.characterName)
        }

        @Test
        fun `should reject a character name on a non actor`() {
            assertFailsWith<InvalidInputException> {
                creditService.addCredit(input(movie(), person(), MovieCreditRole.DIRECTOR, "Cobb"))
            }
        }

        @Test
        fun `should reject a character name longer than the limit`() {
            val tooLong = "a".repeat(MovieCreditService.MAX_CHARACTER_NAME_LENGTH + 1)

            assertFailsWith<InvalidInputException> {
                creditService.addCredit(input(movie(), person(), characterName = tooLong))
            }
        }

        @Test
        fun `should reject the same actor credit twice`() {
            val movie = movie()
            val person = person()
            creditService.addCredit(input(movie, person))

            assertFailsWith<AlreadyExistsException> { creditService.addCredit(input(movie, person)) }
        }

        @Test
        fun `should reject the same director credit twice even though it has no character`() {
            val movie = movie()
            val person = person()
            creditService.addCredit(input(movie, person, MovieCreditRole.DIRECTOR, null))

            assertFailsWith<AlreadyExistsException> {
                creditService.addCredit(input(movie, person, MovieCreditRole.DIRECTOR, null))
            }
        }

        @Test
        fun `should allow the same actor to play two characters in one movie`() {
            val movie = movie()
            val person = person()
            creditService.addCredit(input(movie, person, characterName = "Twin A"))

            val second = creditService.addCredit(input(movie, person, characterName = "Twin B"))

            assertEquals("Twin B", second.characterName)
        }

        @Test
        fun `should allow the same person to hold different roles in one movie`() {
            val movie = movie()
            val person = person()
            creditService.addCredit(input(movie, person, MovieCreditRole.DIRECTOR, null))

            val actor = creditService.addCredit(input(movie, person, MovieCreditRole.ACTOR, "Cameo"))

            assertEquals(MovieCreditRole.ACTOR, actor.role)
        }

        @Test
        fun `should throw not found for an unknown movie`() {
            val request =
                MovieCreditInput(UUID.randomUUID().toString(), person().id.toString(), MovieCreditRole.ACTOR, null)

            assertFailsWith<NotFoundException> { creditService.addCredit(request) }
        }

        @Test
        fun `should throw not found for an unknown person`() {
            val request =
                MovieCreditInput(movie().id.toString(), UUID.randomUUID().toString(), MovieCreditRole.ACTOR, null)

            assertFailsWith<NotFoundException> { creditService.addCredit(request) }
        }

        @Test
        fun `should reject ids that are not uuids`() {
            assertFailsWith<InvalidInputException> {
                creditService.addCredit(
                    MovieCreditInput(
                        "abc",
                        UUID.randomUUID().toString(),
                        MovieCreditRole.ACTOR,
                        null
                    )
                )
            }
            assertFailsWith<InvalidInputException> {
                creditService.addCredit(
                    MovieCreditInput(
                        UUID.randomUUID().toString(),
                        "abc",
                        MovieCreditRole.ACTOR,
                        null
                    )
                )
            }
        }
    }

    @Nested
    inner class ListForMovie {
        @Test
        fun `should list the credits of a movie sorted by name within a role`() {
            val movie = movie()
            creditService.addCredit(input(movie, person("bob"), characterName = "B"))
            creditService.addCredit(input(movie, person("Alice"), characterName = "A"))

            val credits = creditService.listForMovie(movie.id.toString(), null)

            assertEquals(listOf("Alice", "bob"), credits.map { it.person.name })
        }

        @Test
        fun `should filter by role`() {
            val movie = movie()
            creditService.addCredit(input(movie, person("Nolan"), MovieCreditRole.DIRECTOR, null))
            creditService.addCredit(input(movie, person("DiCaprio")))

            val directors = creditService.listForMovie(movie.id.toString(), MovieCreditRole.DIRECTOR)

            assertEquals(listOf("Nolan"), directors.map { it.person.name })
        }

        @Test
        fun `should not include credits from other movies`() {
            val movie = movie("Inception")
            creditService.addCredit(input(movie, person()))
            creditService.addCredit(input(movie("Other"), person("Someone else")))

            assertEquals(1, creditService.listForMovie(movie.id.toString(), null).size)
        }

        @Test
        fun `should return an empty list for a movie with no credits`() {
            assertTrue(creditService.listForMovie(movie().id.toString(), null).isEmpty())
        }

        @Test
        fun `should throw not found for an unknown movie`() {
            assertFailsWith<NotFoundException> { creditService.listForMovie(UUID.randomUUID().toString(), null) }
        }

        @Test
        fun `should reject an id that is not a uuid`() {
            assertFailsWith<InvalidInputException> { creditService.listForMovie("abc", null) }
        }
    }

    @Nested
    inner class ListForPerson {
        @Test
        fun `should list a person's credits with the newest movie first and undated last`() {
            val person = person()
            creditService.addCredit(input(movie("Older", LocalDate.of(2010, 7, 16)), person, characterName = "A"))
            creditService.addCredit(input(movie("Newer", LocalDate.of(2024, 1, 1)), person, characterName = "B"))
            creditService.addCredit(input(movie("Undated", null), person, characterName = "C"))

            val credits = creditService.listForPerson(person.id.toString())

            assertEquals(listOf("Newer", "Older", "Undated"), credits.map { it.movie.title })
        }

        @Test
        fun `should list every credit when a person has several in one movie`() {
            val movie = movie()
            val person = person()
            creditService.addCredit(input(movie, person, MovieCreditRole.DIRECTOR, null))
            creditService.addCredit(input(movie, person, MovieCreditRole.ACTOR, "Cameo"))

            assertEquals(2, creditService.listForPerson(person.id.toString()).size)
        }

        @Test
        fun `should return an empty list for a person with no credits`() {
            assertTrue(creditService.listForPerson(person().id.toString()).isEmpty())
        }

        @Test
        fun `should throw not found for an unknown person`() {
            assertFailsWith<NotFoundException> { creditService.listForPerson(UUID.randomUUID().toString()) }
        }

        @Test
        fun `should reject an id that is not a uuid`() {
            assertFailsWith<InvalidInputException> { creditService.listForPerson("abc") }
        }
    }

    @Nested
    inner class UpdateCredit {
        @Test
        fun `should change the character of an actor credit`() {
            val credit = creditService.addCredit(input(movie(), person(), characterName = "Cobb"))

            val updated = creditService.updateCredit(credit.id.toString(), MovieCreditRole.ACTOR, "Dom Cobb")

            assertEquals("Dom Cobb", updated.characterName)
        }

        @Test
        fun `should change an actor into a director and clear the character`() {
            val credit = creditService.addCredit(input(movie(), person(), characterName = "Cobb"))

            val updated = creditService.updateCredit(credit.id.toString(), MovieCreditRole.DIRECTOR, null)

            assertEquals(MovieCreditRole.DIRECTOR, updated.role)
            assertNull(updated.characterName)
        }

        @Test
        fun `should return the credit with its movie and person`() {
            val credit = creditService.addCredit(input(movie("Inception"), person("DiCaprio")))

            val updated = creditService.updateCredit(credit.id.toString(), MovieCreditRole.ACTOR, "Cobb")

            assertEquals("Inception", updated.movie.title)
            assertEquals("DiCaprio", updated.person.name)
        }

        @Test
        fun `should trim the character name and treat a blank one as none`() {
            val credit = creditService.addCredit(input(movie(), person(), characterName = "Cobb"))

            assertEquals(
                "Mal",
                creditService.updateCredit(credit.id.toString(), MovieCreditRole.ACTOR, "  Mal  ").characterName
            )
            assertNull(creditService.updateCredit(credit.id.toString(), MovieCreditRole.ACTOR, "   ").characterName)
        }

        @Test
        fun `should move updated at forward and keep created at when something changes`() {
            val credit = creditService.addCredit(input(movie(), person(), characterName = "Cobb"))
            val createdAt = credit.createdAt
            val before = credit.updatedAt
            Thread.sleep(5) // make sure the clock has moved on

            val updated = creditService.updateCredit(credit.id.toString(), MovieCreditRole.ACTOR, "Dom Cobb")

            assertTrue(updated.updatedAt.isAfter(before))
            assertEquals(createdAt, updated.createdAt)
        }

        @Test
        fun `should accept the credit's own values without changing anything`() {
            val credit = creditService.addCredit(input(movie(), person(), characterName = "Cobb"))
            val before = credit.updatedAt

            val updated = creditService.updateCredit(credit.id.toString(), MovieCreditRole.ACTOR, "Cobb")

            assertEquals(before, updated.updatedAt)
        }

        @Test
        fun `should reject a character name on a non actor`() {
            val credit = creditService.addCredit(input(movie(), person(), characterName = "Cobb"))

            assertFailsWith<InvalidInputException> {
                creditService.updateCredit(credit.id.toString(), MovieCreditRole.DIRECTOR, "Cobb")
            }
        }

        @Test
        fun `should reject a change that duplicates another credit`() {
            val movie = movie()
            val person = person()
            creditService.addCredit(input(movie, person, characterName = "Twin A"))
            val second = creditService.addCredit(input(movie, person, characterName = "Twin B"))

            assertFailsWith<AlreadyExistsException> {
                creditService.updateCredit(second.id.toString(), MovieCreditRole.ACTOR, "Twin A")
            }
        }

        @Test
        fun `should throw not found for a credit that does not exist`() {
            assertFailsWith<NotFoundException> {
                creditService.updateCredit(UUID.randomUUID().toString(), MovieCreditRole.ACTOR, null)
            }
        }

        @Test
        fun `should reject an id that is not a uuid`() {
            assertFailsWith<InvalidInputException> { creditService.updateCredit("abc", MovieCreditRole.ACTOR, null) }
        }
    }

    @Nested
    inner class DeleteCredit {
        @Test
        fun `should delete the credit but keep the movie and the person`() {
            val movie = movie()
            val person = person()
            val credit = creditService.addCredit(input(movie, person))

            creditService.deleteCredit(credit.id.toString())

            assertTrue(creditService.listForMovie(movie.id.toString(), null).isEmpty())
            assertTrue(movieRepository.findById(movie.id!!).isPresent)
            assertTrue(personRepository.findById(person.id!!).isPresent)
        }

        @Test
        fun `should only delete the requested credit`() {
            val movie = movie()
            val person = person()
            val remove = creditService.addCredit(input(movie, person, characterName = "Twin A"))
            creditService.addCredit(input(movie, person, characterName = "Twin B"))

            creditService.deleteCredit(remove.id.toString())

            assertEquals(
                listOf("Twin B"),
                creditService.listForMovie(movie.id.toString(), null).map { it.characterName })
        }

        @Test
        fun `should allow the same credit to be added again after deleting it`() {
            val movie = movie()
            val person = person()
            val credit = creditService.addCredit(input(movie, person))
            creditService.deleteCredit(credit.id.toString())

            val again = creditService.addCredit(input(movie, person))

            assertEquals("Cobb", again.characterName)
        }

        @Test
        fun `should throw not found for a credit that does not exist`() {
            assertFailsWith<NotFoundException> { creditService.deleteCredit(UUID.randomUUID().toString()) }
        }

        @Test
        fun `should throw not found when deleting the same credit twice`() {
            val credit = creditService.addCredit(input(movie(), person()))
            creditService.deleteCredit(credit.id.toString())

            assertFailsWith<NotFoundException> { creditService.deleteCredit(credit.id.toString()) }
        }

        @Test
        fun `should reject an id that is not a uuid`() {
            assertFailsWith<InvalidInputException> { creditService.deleteCredit("abc") }
        }
    }
}