package com.moviecatalogue.catalogue_service.service

import com.moviecatalogue.catalogue_service.entity.MovieCredit
import com.moviecatalogue.catalogue_service.entity.MovieCreditRole
import com.moviecatalogue.catalogue_service.entity.Person
import com.moviecatalogue.catalogue_service.exception.FailedPreconditionException
import com.moviecatalogue.catalogue_service.exception.InvalidInputException
import com.moviecatalogue.catalogue_service.exception.NotFoundException
import com.moviecatalogue.catalogue_service.helper.Paging
import com.moviecatalogue.catalogue_service.helper.Parsing
import com.moviecatalogue.catalogue_service.model.PageResult
import com.moviecatalogue.catalogue_service.model.PersonInput
import com.moviecatalogue.catalogue_service.model.PersonListQuery
import com.moviecatalogue.catalogue_service.repository.PersonRepository
import com.moviecatalogue.catalogue_service.repository.MovieCreditRepository
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Sort
import org.springframework.data.jpa.domain.Specification
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Clock
import java.time.LocalDate
import java.util.UUID

@Service
class PersonService(
    private val personRepository: PersonRepository,
    private val creditRepository: MovieCreditRepository,
    private val clock: Clock,
) {
    companion object {
        const val MAX_NAME_LENGTH = 255
        const val MAX_DESCRIPTION_LENGTH = 5000
    }

    private data class ValidPerson(
        val name: String,
        val description: String?,
        val birthDate: LocalDate?,
    )

    @Transactional
    fun createPerson(input: PersonInput): Person {
        val valid = validate(input)
        return personRepository.save(
            Person(name = valid.name, description = valid.description, birthDate = valid.birthDate),
        )
    }

    @Transactional(readOnly = true)
    fun getPerson(id: String): Person =
        personRepository.findById(Parsing.parseUuid(id, "id"))
            .orElseThrow { NotFoundException("person not found: $id") }

    @Transactional(readOnly = true)
    fun listPeople(query: PersonListQuery): PageResult<Person> {
        val size = Paging.effectiveSize(query.page, query.size)

        var spec: Specification<Person> = Specification { _, _, cb -> cb.conjunction() }
        query.role?.let { spec = spec.and(hasCreditAs(it)) }

        val sort = Sort.by(Sort.Order.asc("name").ignoreCase(), Sort.Order.asc("id"))
        val page = personRepository.findAll(spec, PageRequest.of(query.page, size, sort))

        return PageResult(page.content, query.page, size, page.totalElements, page.totalPages)
    }

    @Transactional
    fun updatePerson(id: String, input: PersonInput): Person {
        val personId = Parsing.parseUuid(id, "id")
        val valid = validate(input)

        val person = personRepository.findById(personId)
            .orElseThrow { NotFoundException("person not found: $id") }

        person.name = valid.name
        person.description = valid.description
        person.birthDate = valid.birthDate
        person.updatedAt = clock.instant()

        return personRepository.saveAndFlush(person)
    }

    @Transactional
    fun deletePerson(id: String) {
        val person = personRepository.findById(Parsing.parseUuid(id, "id"))
            .orElseThrow { NotFoundException("person not found: $id") }

        if (creditRepository.existsByPersonId(requireNotNull(person.id))) {
            throw FailedPreconditionException("person still has credits; remove them before deleting the person")
        }

        personRepository.delete(person)
        personRepository.flush()
    }

    private fun hasCreditAs(role: MovieCreditRole) = Specification<Person> { root, query, cb ->
        val credits = query!!.subquery(UUID::class.java)
        val credit = credits.from(MovieCredit::class.java)
        credits.select(credit.get<UUID>("id"))
            .where(
                cb.equal(credit.get<Person>("person"), root),
                cb.equal(credit.get<MovieCreditRole>("role"), role),
            )
        cb.exists(credits)
    }

    private fun validate(input: PersonInput): ValidPerson {
        val name = input.name.trim()
        if (name.isEmpty()) throw InvalidInputException("name must not be blank")
        if (name.length > MAX_NAME_LENGTH) {
            throw InvalidInputException("name must be at most $MAX_NAME_LENGTH characters")
        }

        val description = input.description?.trim()?.takeIf { it.isNotEmpty() }
        if (description != null && description.length > MAX_DESCRIPTION_LENGTH) {
            throw InvalidInputException("description must be at most $MAX_DESCRIPTION_LENGTH characters")
        }

        val birthDate = input.birthDate?.let { Parsing.parseIsoDate(it, "birth_date") }
        if (birthDate != null && birthDate.isAfter(LocalDate.now(clock))) {
            throw InvalidInputException("birth_date must not be in the future")
        }

        return ValidPerson(name, description, birthDate)
    }
}