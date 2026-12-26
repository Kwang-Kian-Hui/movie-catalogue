package com.moviecatalogue.catalogue_service

import com.moviecatalogue.catalogue_service.entity.Movie
import com.moviecatalogue.catalogue_service.entity.MovieStatus
import com.moviecatalogue.catalogue_service.entity.Person
import com.moviecatalogue.catalogue_service.exception.InvalidInputException
import com.moviecatalogue.catalogue_service.helper.Paging
import com.moviecatalogue.catalogue_service.repository.MovieRepository
import com.moviecatalogue.catalogue_service.repository.PersonRepository
import com.moviecatalogue.catalogue_service.service.SearchService
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.transaction.annotation.Transactional
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

@Transactional
class SearchServiceTest(
    @Autowired private val searchService: SearchService,
    @Autowired private val movieRepository: MovieRepository,
    @Autowired private val personRepository: PersonRepository,
) : PostgresIntegrationTest() {

    private fun movie(title: String) =
        movieRepository.save(Movie(title = title, status = MovieStatus.ENDED, duration = 100))

    private fun person(name: String) = personRepository.save(Person(name = name))

    private fun search(query: String, limit: Int = 0) = searchService.search(query, limit)

    @Test
    fun `should find movies whose title contains the query ignoring case`() {
        movie("The Dark Knight")
        movie("Interstellar")

        val result = search("DARK")

        assertEquals(listOf("The Dark Knight"), result.movies.map { it.title })
    }

    @Test
    fun `should find people whose name contains the query ignoring case`() {
        person("Christopher Nolan")
        person("Christian Bale")
        person("Hans Zimmer")

        val result = search("christ")

        assertEquals(listOf("Christian Bale", "Christopher Nolan"), result.people.map { it.name })
    }

    @Test
    fun `should return movies and people matching the same query`() {
        movie("Nolan Retrospective")
        person("Christopher Nolan")

        val result = search("nolan")

        assertEquals(1, result.movies.size)
        assertEquals(1, result.people.size)
    }

    @Test
    fun `should sort results by title ignoring case`() {
        listOf("star b", "Star A", "star c").forEach { movie(it) }

        assertEquals(listOf("Star A", "star b", "star c"), search("star").movies.map { it.title })
    }

    @Test
    fun `should trim the query`() {
        movie("Inception")

        assertEquals(1, search("  inception  ").movies.size)
    }

    @Test
    fun `should return empty lists when nothing matches`() {
        movie("Inception")
        person("Christopher Nolan")

        val result = search("zzz")

        assertTrue(result.movies.isEmpty())
        assertTrue(result.people.isEmpty())
    }

    @Test
    fun `should apply the limit to movies and people separately`() {
        repeat(3) { movie("Limit Movie $it") }
        repeat(3) { person("Limit Person $it") }

        val result = search("limit", limit = 2)

        assertEquals(2, result.movies.size)
        assertEquals(2, result.people.size)
    }

    @Test
    fun `should use the default limit when none is given`() {
        repeat(12) { movie("Many $it") }

        assertEquals(Paging.DEFAULT_PAGE_SIZE, search("many").movies.size)
    }

    @Test
    fun `should cap the limit at the maximum`() {
        repeat(Paging.MAX_PAGE_SIZE + 5) { movie("Cap $it") }

        assertEquals(Paging.MAX_PAGE_SIZE, search("cap", limit = 1000).movies.size)
    }

    @Test
    fun `should treat percent and underscore as plain characters`() {
        movie("100% Wolf")
        movie("Other")
        movie("A_B")
        movie("AxB")

        assertEquals(listOf("100% Wolf"), search("%").movies.map { it.title })
        assertEquals(listOf("A_B"), search("a_b").movies.map { it.title })
    }

    @Test
    fun `should reject a blank query`() {
        assertFailsWith<InvalidInputException> { search("   ") }
    }

    @Test
    fun `should reject a query longer than the limit`() {
        assertFailsWith<InvalidInputException> { search("a".repeat(SearchService.MAX_QUERY_LENGTH + 1)) }
    }

    @Test
    fun `should reject a negative limit`() {
        assertFailsWith<InvalidInputException> { search("any", limit = -1) }
    }
}