package com.moviecatalogue.catalogue_service.service

import com.moviecatalogue.catalogue_service.exception.InvalidInputException
import com.moviecatalogue.catalogue_service.helper.Paging
import com.moviecatalogue.catalogue_service.model.SearchResult
import com.moviecatalogue.catalogue_service.repository.MovieRepository
import com.moviecatalogue.catalogue_service.repository.PersonRepository
import org.hibernate.Hibernate
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Sort
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class SearchService(
    private val movieRepository: MovieRepository,
    private val personRepository: PersonRepository,
) {
    companion object {
        const val MAX_QUERY_LENGTH = 100
    }

    @Transactional(readOnly = true)
    fun search(query: String, limit: Int): SearchResult {
        val term = query.trim()
        if (term.isEmpty()) throw InvalidInputException("query must not be blank")
        if (term.length > MAX_QUERY_LENGTH) {
            throw InvalidInputException("query must be at most $MAX_QUERY_LENGTH characters")
        }
        val size = Paging.effectiveLimit(limit)

        val movies = movieRepository.findByTitleContainingIgnoreCase(
            term,
            PageRequest.of(0, size, Sort.by(Sort.Order.asc("title").ignoreCase(), Sort.Order.asc("id"))),
        )
        
        movies.forEach { Hibernate.initialize(it.genres) }

        val people = personRepository.findByNameContainingIgnoreCase(
            term,
            PageRequest.of(0, size, Sort.by(Sort.Order.asc("name").ignoreCase(), Sort.Order.asc("id"))),
        )

        return SearchResult(movies, people)
    }
}