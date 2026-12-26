package com.moviecatalogue.catalogue_service

import com.moviecatalogue.catalogue.v1.SearchRequest
import com.moviecatalogue.catalogue.v1.SearchResponse
import com.moviecatalogue.catalogue_service.entity.Movie
import com.moviecatalogue.catalogue_service.entity.MovieStatus
import com.moviecatalogue.catalogue_service.entity.Person
import com.moviecatalogue.catalogue_service.fakes.RecordingObserver
import com.moviecatalogue.catalogue_service.grpc.SearchGrpcService
import com.moviecatalogue.catalogue_service.repository.GenreRepository
import com.moviecatalogue.catalogue_service.repository.MovieRepository
import com.moviecatalogue.catalogue_service.repository.PersonRepository
import io.grpc.Status
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SearchGrpcServiceTest(
    @Autowired private val grpcService: SearchGrpcService,
    @Autowired private val movieRepository: MovieRepository,
    @Autowired private val personRepository: PersonRepository,
    @Autowired private val genreRepository: GenreRepository,
) : PostgresIntegrationTest() {

    private val movieIds = mutableListOf<UUID>()
    private val personIds = mutableListOf<UUID>()

    @AfterEach
    fun cleanUp() {
        movieRepository.deleteAllById(movieIds)
        personRepository.deleteAllById(personIds)
        movieIds.clear()
        personIds.clear()
    }

    private fun search(query: String, limit: Int = 0): RecordingObserver<SearchResponse> {
        val observer = RecordingObserver<SearchResponse>()
        grpcService.search(SearchRequest.newBuilder().setQuery(query).setLimit(limit).build(), observer)
        return observer
    }

    @Test
    fun `should return matching movies with their genres and matching people`() {
        val movie = Movie(title = "Zebra Movie", status = MovieStatus.ENDED, duration = 100)
        movie.genres.add(genreRepository.findAll().first { it.name == "Drama" })
        movieIds += requireNotNull(movieRepository.save(movie).id)
        personIds += requireNotNull(personRepository.save(Person(name = "Zebra Person")).id)

        val observer = search("zebra")

        val response = observer.values.single()
        assertTrue(observer.completed)
        assertEquals(listOf("Zebra Movie"), response.moviesList.map { it.title })
        assertEquals(listOf("Drama"), response.getMovies(0).genresList.map { it.name })
        assertEquals(listOf("Zebra Person"), response.peopleList.map { it.name })
    }

    @Test
    fun `should return empty lists when nothing matches`() {
        val response = search("no-such-title-anywhere").values.single()

        assertEquals(0, response.moviesCount)
        assertEquals(0, response.peopleCount)
    }

    @Test
    fun `should return INVALID_ARGUMENT for a blank query`() {
        val observer = search("  ")

        assertEquals(Status.Code.INVALID_ARGUMENT, Status.fromThrowable(observer.error).code)
    }
}