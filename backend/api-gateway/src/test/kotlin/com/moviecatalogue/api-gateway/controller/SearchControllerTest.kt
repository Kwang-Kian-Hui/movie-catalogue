package com.moviecatalogue.api_gateway.controller

import com.moviecatalogue.api_gateway.error.GrpcExceptionResolver
import com.moviecatalogue.api_gateway.fakes.FakeGrpcConfig
import com.moviecatalogue.api_gateway.fakes.FakeSearchService
import com.moviecatalogue.api_gateway.fakes.TestData
import com.moviecatalogue.api_gateway.service.MovieService
import com.moviecatalogue.catalogue.v1.SearchResponse
import io.grpc.Status
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.graphql.test.autoconfigure.GraphQlTest
import org.springframework.context.annotation.Import
import org.springframework.graphql.test.tester.GraphQlTester
import kotlin.test.assertEquals

@GraphQlTest(controllers = [SearchController::class, MovieController::class])
@Import(FakeGrpcConfig::class, GrpcExceptionResolver::class, MovieService::class)
class SearchControllerTest {
    @Autowired
    lateinit var graphQlTester: GraphQlTester

    @Autowired
    lateinit var fakeSearch: FakeSearchService

    @BeforeEach
    fun setUp() {
        fakeSearch.reset()
    }

    @Test
    fun `should return movies and people`() {
        fakeSearch.response = SearchResponse.newBuilder()
            .addMovies(TestData.movie("m1", "Arrival"))
            .addPeople(TestData.person("p1", "Amy Adams"))
            .addPeople(TestData.person("p2", "Adam Driver"))
            .build()

        val response = graphQlTester.document(
            "{ search(query: \"ar\") { movies { title } people { name } } }",
        ).execute()

        response.path("search.movies[*].title").entityList(String::class.java).containsExactly("Arrival")
        response.path("search.people[*].name").entityList(String::class.java)
            .containsExactly("Amy Adams", "Adam Driver")
    }

    @Test
    fun `should forward the query and limit`() {
        graphQlTester.document("{ search(query: \"arrival\", limit: 5) { movies { id } } }").execute()

        val request = fakeSearch.lastRequest!!
        assertEquals("arrival", request.query)
        assertEquals(5, request.limit)
    }

    @Test
    fun `should send zero as the limit when none is given`() {
        graphQlTester.document("{ search(query: \"arrival\") { movies { id } } }").execute()

        assertEquals(0, fakeSearch.lastRequest!!.limit)
    }

    @Test
    fun `should return empty groups when nothing matches`() {
        val response = graphQlTester.document(
            "{ search(query: \"zzz\") { movies { id } people { id } } }",
        ).execute()

        response.path("search.movies").entityList(Any::class.java).hasSize(0)
        response.path("search.people").entityList(Any::class.java).hasSize(0)
    }

    @Test
    fun `should resolve art urls for movie results`() {
        fakeSearch.response = SearchResponse.newBuilder()
            .addMovies(TestData.movie("m1", "Arrival", artId = "art-1"))
            .build()

        graphQlTester.document("{ search(query: \"ar\") { movies { artUrl } } }")
            .execute()
            .path("search.movies[0].artUrl").entity(String::class.java)
            .isEqualTo("http://art.test/movie-art/art-1")
    }

    @Test
    fun `should translate an invalid query into a graphql error`() {
        fakeSearch.failWith = Status.INVALID_ARGUMENT.withDescription("query must not be blank")

        graphQlTester.document("{ search(query: \" \") { movies { id } } }")
            .execute()
            .errors()
            .satisfy { errors ->
                assertEquals(1, errors.size)
                assertEquals("query must not be blank", errors[0].message)
                assertEquals("INVALID_INPUT", errors[0].extensions["code"])
            }
    }
}