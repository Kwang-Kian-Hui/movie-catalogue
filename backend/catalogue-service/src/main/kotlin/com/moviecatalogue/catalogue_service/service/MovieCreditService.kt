package com.moviecatalogue.catalogue_service.service

import com.moviecatalogue.catalogue_service.entity.MovieCredit
import com.moviecatalogue.catalogue_service.entity.MovieCreditRole
import com.moviecatalogue.catalogue_service.exception.AlreadyExistsException
import com.moviecatalogue.catalogue_service.exception.InvalidInputException
import com.moviecatalogue.catalogue_service.exception.NotFoundException
import com.moviecatalogue.catalogue_service.helper.Parsing
import com.moviecatalogue.catalogue_service.model.MovieCreditInput
import com.moviecatalogue.catalogue_service.repository.MovieCreditRepository
import com.moviecatalogue.catalogue_service.repository.MovieRepository
import com.moviecatalogue.catalogue_service.repository.PersonRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Clock

@Service
class MovieCreditService(
    private val creditRepository: MovieCreditRepository,
    private val movieRepository: MovieRepository,
    private val personRepository: PersonRepository,
    private val clock: Clock,
) {
    companion object {
        const val MAX_CHARACTER_NAME_LENGTH = 255
    }

    @Transactional
    fun addCredit(input: MovieCreditInput): MovieCredit {
        val movieId = Parsing.parseUuid(input.movieId, "movie_id")
        val personId = Parsing.parseUuid(input.personId, "person_id")
        val characterName = validatedCharacterName(input.role, input.characterName)

        val movie = movieRepository.findWithGenresById(movieId)
            ?: throw NotFoundException("movie not found: ${input.movieId}")
        val person = personRepository.findById(personId)
            .orElseThrow { NotFoundException("person not found: ${input.personId}") }

        if (creditRepository.existsByMovieIdAndPersonIdAndRoleAndCharacterName(
                movieId,
                personId,
                input.role,
                characterName
            )
        ) {
            throw AlreadyExistsException("this person already has the same credit on this movie")
        }

        return creditRepository.saveAndFlush(MovieCredit(movie, person, input.role, characterName))
    }

    @Transactional(readOnly = true)
    fun listForMovie(movieId: String, role: MovieCreditRole?): List<MovieCredit> {
        val id = Parsing.parseUuid(movieId, "movie_id")
        if (!movieRepository.existsById(id)) throw NotFoundException("movie not found: $movieId")

        return if (role == null) creditRepository.listForMovie(id) else creditRepository.listForMovieAndRole(id, role)
    }

    @Transactional(readOnly = true)
    fun listForPerson(personId: String): List<MovieCredit> {
        val id = Parsing.parseUuid(personId, "person_id")
        if (!personRepository.existsById(id)) throw NotFoundException("person not found: $personId")

        return creditRepository.listForPerson(id)
    }

    @Transactional
    fun updateCredit(id: String, role: MovieCreditRole, characterName: String?): MovieCredit {
        val creditId = Parsing.parseUuid(id, "id")
        val newCharacterName = validatedCharacterName(role, characterName)

        val credit = creditRepository.findWithDetailsById(creditId)
            ?: throw NotFoundException("credit not found: $id")

        if (credit.role != role || credit.characterName != newCharacterName) {
            val duplicate = creditRepository.existsByMovieIdAndPersonIdAndRoleAndCharacterName(
                requireNotNull(credit.movie.id),
                requireNotNull(credit.person.id),
                role,
                newCharacterName,
            )
            if (duplicate) throw AlreadyExistsException("this person already has the same credit on this movie")

            credit.role = role
            credit.characterName = newCharacterName
            credit.updatedAt = clock.instant()
        }

        return creditRepository.saveAndFlush(credit)
    }

    @Transactional
    fun deleteCredit(id: String) {
        val credit = creditRepository.findById(Parsing.parseUuid(id, "id"))
            .orElseThrow { NotFoundException("credit not found: $id") }

        creditRepository.delete(credit)
        creditRepository.flush()
    }

    private fun validatedCharacterName(role: MovieCreditRole, characterName: String?): String? {
        val name = characterName?.trim()?.takeIf { it.isNotEmpty() }
        if (name != null && role != MovieCreditRole.ACTOR) {
            throw InvalidInputException("character_name is only allowed for actors")
        }
        if (name != null && name.length > MAX_CHARACTER_NAME_LENGTH) {
            throw InvalidInputException("character_name must be at most $MAX_CHARACTER_NAME_LENGTH characters")
        }
        return name
    }
}