package com.moviecatalogue.catalogue_service

import com.moviecatalogue.catalogue_service.entity.Movie
import com.moviecatalogue.catalogue_service.entity.MovieCredit
import com.moviecatalogue.catalogue_service.entity.MovieCreditRole
import com.moviecatalogue.catalogue_service.entity.MovieStatus
import com.moviecatalogue.catalogue_service.entity.Person
import com.moviecatalogue.catalogue_service.exception.FailedPreconditionException
import com.moviecatalogue.catalogue_service.exception.InvalidInputException
import com.moviecatalogue.catalogue_service.exception.NotFoundException
import com.moviecatalogue.catalogue_service.helper.Paging
import com.moviecatalogue.catalogue_service.model.PageResult
import com.moviecatalogue.catalogue_service.model.PersonInput
import com.moviecatalogue.catalogue_service.model.PersonListQuery
import com.moviecatalogue.catalogue_service.repository.MovieCreditRepository
import com.moviecatalogue.catalogue_service.repository.MovieRepository
import com.moviecatalogue.catalogue_service.service.PersonService
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.transaction.annotation.Transactional
import java.time.Clock
import java.time.LocalDate
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

@Transactional
class PersonServiceTest(
    @Autowired private val personService: PersonService,
    @Autowired private val movieRepository: MovieRepository,
    @Autowired private val creditRepository: MovieCreditRepository,
    @Autowired private val clock: Clock,
) : PostgresIntegrationTest() {

    private fun input(
        name: String = "Christopher Nolan",
        description: String? = null,
        birthDate: String? = null,
    ) = PersonInput(name = name, description = description, birthDate = birthDate)

    @Nested
    inner class CreatePerson {
        @Test
        fun `should save a person with all fields`() {
            val person = personService.createPerson(
                input(description = "British-American director", birthDate = "1970-07-30"),
            )

            assertEquals("Christopher Nolan", person.name)
            assertEquals("British-American director", person.description)
            assertEquals(LocalDate.of(1970, 7, 30), person.birthDate)
        }

        @Test
        fun `should trim the name and turn a blank description into null`() {
            val person = personService.createPerson(input(name = "  Christopher Nolan  ", description = "   "))

            assertEquals("Christopher Nolan", person.name)
            assertNull(person.description)
        }

        @Test
        fun `should accept a person with only a name`() {
            val person = personService.createPerson(input())

            assertNull(person.description)
            assertNull(person.birthDate)
        }

        @Test
        fun `should allow two people with the same name`() {
            val first = personService.createPerson(input(name = "Chris Evans"))
            val second = personService.createPerson(input(name = "Chris Evans"))

            assertTrue(first.id != second.id)
        }

        @Test
        fun `should accept a birth date of today`() {
            val today = LocalDate.now(clock).toString()

            val person = personService.createPerson(input(birthDate = today))

            assertEquals(LocalDate.parse(today), person.birthDate)
        }

        @Test
        fun `should reject a blank name`() {
            assertFailsWith<InvalidInputException> { personService.createPerson(input(name = "   ")) }
        }

        @Test
        fun `should reject a name longer than the limit`() {
            val tooLong = "a".repeat(PersonService.MAX_NAME_LENGTH + 1)

            assertFailsWith<InvalidInputException> { personService.createPerson(input(name = tooLong)) }
        }

        @Test
        fun `should reject a description longer than the limit`() {
            val tooLong = "a".repeat(PersonService.MAX_DESCRIPTION_LENGTH + 1)

            assertFailsWith<InvalidInputException> { personService.createPerson(input(description = tooLong)) }
        }

        @Test
        fun `should reject a birth date in the wrong format`() {
            assertFailsWith<InvalidInputException> { personService.createPerson(input(birthDate = "30/07/1970")) }
            assertFailsWith<InvalidInputException> { personService.createPerson(input(birthDate = "1970-02-30")) }
        }

        @Test
        fun `should reject a birth date in the future`() {
            assertFailsWith<InvalidInputException> { personService.createPerson(input(birthDate = "2999-01-01")) }
        }
    }

    @Nested
    inner class GetPerson {
        @Test
        fun `should return a saved person`() {
            val created = personService.createPerson(input())

            assertEquals("Christopher Nolan", personService.getPerson(created.id.toString()).name)
        }

        @Test
        fun `should throw not found for an id that does not exist`() {
            assertFailsWith<NotFoundException> { personService.getPerson(UUID.randomUUID().toString()) }
        }

        @Test
        fun `should reject an id that is not a uuid`() {
            assertFailsWith<InvalidInputException> { personService.getPerson("abc") }
        }
    }

    @Nested
    inner class ListPeople {
        private fun query(page: Int = 0, size: Int = 10, role: MovieCreditRole? = null) =
            PersonListQuery(page, size, role)

        private fun PageResult<Person>.names() = items.map { it.name }

        private fun movie() =
            movieRepository.save(Movie(title = "Test Movie", status = MovieStatus.ENDED, duration = 100))

        private fun credit(person: Person, movie: Movie, role: MovieCreditRole) =
            creditRepository.saveAndFlush(MovieCredit(movie, person, role))

        @Test
        fun `should use the default page size when none is given`() {
            repeat(12) { personService.createPerson(input(name = "Person $it")) }

            val result = personService.listPeople(query(size = 0))

            assertEquals(Paging.DEFAULT_PAGE_SIZE, result.size)
            assertEquals(10, result.items.size)
            assertEquals(12L, result.totalItems)
            assertEquals(2, result.totalPages)
        }

        @Test
        fun `should return the remaining people on the last page`() {
            repeat(12) { personService.createPerson(input(name = "Person $it")) }

            val result = personService.listPeople(query(page = 1))

            assertEquals(2, result.items.size)
        }

        @Test
        fun `should cap the page size at the maximum`() {
            assertEquals(Paging.MAX_PAGE_SIZE, personService.listPeople(query(size = 1000)).size)
        }

        @Test
        fun `should return an empty page when there are no people`() {
            val result = personService.listPeople(query())

            assertTrue(result.items.isEmpty())
            assertEquals(0L, result.totalItems)
            assertEquals(0, result.totalPages)
        }

        @Test
        fun `should reject a negative page or size`() {
            assertFailsWith<InvalidInputException> { personService.listPeople(query(page = -1)) }
            assertFailsWith<InvalidInputException> { personService.listPeople(query(size = -1)) }
        }

        @Test
        fun `should sort by name ignoring case`() {
            listOf("bob", "Alice", "carol").forEach { personService.createPerson(input(name = it)) }

            assertEquals(listOf("Alice", "bob", "carol"), personService.listPeople(query()).names())
        }

        @Test
        fun `should only list people with a credit in the requested role`() {
            val nolan = personService.createPerson(input(name = "Nolan"))
            val dicaprio = personService.createPerson(input(name = "DiCaprio"))
            val movie = movie()
            credit(nolan, movie, MovieCreditRole.DIRECTOR)
            credit(dicaprio, movie, MovieCreditRole.ACTOR)

            assertEquals(listOf("Nolan"), personService.listPeople(query(role = MovieCreditRole.DIRECTOR)).names())
            assertEquals(listOf("DiCaprio", "Nolan"), personService.listPeople(query()).names())
        }

        @Test
        fun `should list a person once even with several credits in that role`() {
            val nolan = personService.createPerson(input(name = "Nolan"))
            credit(nolan, movie(), MovieCreditRole.DIRECTOR)
            credit(nolan, movie(), MovieCreditRole.DIRECTOR)

            val result = personService.listPeople(query(role = MovieCreditRole.DIRECTOR))

            assertEquals(listOf("Nolan"), result.names())
            assertEquals(1L, result.totalItems)
        }

        @Test
        fun `should leave out people with no credits when filtering by role`() {
            personService.createPerson(input(name = "No Credits"))

            assertTrue(personService.listPeople(query(role = MovieCreditRole.ACTOR)).items.isEmpty())
        }
    }

    @Nested
    inner class UpdatePerson {
        @Test
        fun `should replace every field`() {
            val created = personService.createPerson(
                input(description = "Old", birthDate = "1970-07-30"),
            )

            val updated = personService.updatePerson(
                created.id.toString(),
                input(name = "Emma Thomas", description = "New", birthDate = "1971-12-09"),
            )

            assertEquals("Emma Thomas", updated.name)
            assertEquals("New", updated.description)
            assertEquals(LocalDate.of(1971, 12, 9), updated.birthDate)
        }

        @Test
        fun `should clear optional fields that are left out`() {
            val created = personService.createPerson(input(description = "Old", birthDate = "1970-07-30"))

            val updated = personService.updatePerson(created.id.toString(), input(description = null, birthDate = null))

            assertNull(updated.description)
            assertNull(updated.birthDate)
        }

        @Test
        fun `should move updated at forward and keep created at`() {
            val created = personService.createPerson(input())
            val createdAt = created.createdAt
            val before = created.updatedAt
            Thread.sleep(5) // make sure the clock has moved on

            val updated = personService.updatePerson(created.id.toString(), input(name = "Renamed"))

            assertTrue(updated.updatedAt.isAfter(before))
            assertEquals(createdAt, updated.createdAt)
        }

        @Test
        fun `should leave the person unchanged when validation fails`() {
            val created = personService.createPerson(input(name = "Original"))

            assertFailsWith<InvalidInputException> {
                personService.updatePerson(created.id.toString(), input(name = "Changed", birthDate = "2999-01-01"))
            }

            assertEquals("Original", personService.getPerson(created.id.toString()).name)
        }

        @Test
        fun `should reject a blank name`() {
            val created = personService.createPerson(input())

            assertFailsWith<InvalidInputException> {
                personService.updatePerson(created.id.toString(), input(name = "  "))
            }
        }

        @Test
        fun `should throw not found for a person that does not exist`() {
            assertFailsWith<NotFoundException> {
                personService.updatePerson(UUID.randomUUID().toString(), input())
            }
        }

        @Test
        fun `should reject an id that is not a uuid`() {
            assertFailsWith<InvalidInputException> { personService.updatePerson("abc", input()) }
        }
    }

    @Nested
    inner class DeletePerson {
        private fun credit(person: Person, role: MovieCreditRole = MovieCreditRole.ACTOR): MovieCredit {
            val movie = movieRepository.save(Movie(title = "Test Movie", status = MovieStatus.ENDED, duration = 100))
            return creditRepository.saveAndFlush(MovieCredit(movie, person, role))
        }

        @Test
        fun `should delete a person who has no credits`() {
            val created = personService.createPerson(input())

            personService.deletePerson(created.id.toString())

            assertFailsWith<NotFoundException> { personService.getPerson(created.id.toString()) }
        }

        @Test
        fun `should refuse to delete a person who still has credits`() {
            val person = personService.createPerson(input())
            credit(person)

            assertFailsWith<FailedPreconditionException> { personService.deletePerson(person.id.toString()) }

            assertEquals("Christopher Nolan", personService.getPerson(person.id.toString()).name)
        }

        @Test
        fun `should allow deleting a person once their credits are removed`() {
            val person = personService.createPerson(input())
            val credit = credit(person)
            creditRepository.delete(credit)

            personService.deletePerson(person.id.toString())

            assertFailsWith<NotFoundException> { personService.getPerson(person.id.toString()) }
        }

        @Test
        fun `should not touch other people`() {
            val keep = personService.createPerson(input(name = "Keep"))
            val remove = personService.createPerson(input(name = "Remove"))

            personService.deletePerson(remove.id.toString())

            assertEquals("Keep", personService.getPerson(keep.id.toString()).name)
        }

        @Test
        fun `should throw not found for a person that does not exist`() {
            assertFailsWith<NotFoundException> { personService.deletePerson(UUID.randomUUID().toString()) }
        }

        @Test
        fun `should reject an id that is not a uuid`() {
            assertFailsWith<InvalidInputException> { personService.deletePerson("abc") }
        }
    }
}