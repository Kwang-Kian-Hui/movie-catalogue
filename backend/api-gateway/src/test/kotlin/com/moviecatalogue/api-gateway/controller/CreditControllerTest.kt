package com.moviecatalogue.api_gateway.controller

import com.moviecatalogue.api_gateway.error.GrpcExceptionResolver
import com.moviecatalogue.api_gateway.fakes.FakeGrpcConfig
import com.moviecatalogue.api_gateway.fakes.FakeMovieCreditService
import com.moviecatalogue.api_gateway.fakes.FakeMovieService
import com.moviecatalogue.api_gateway.fakes.FakePersonService
import com.moviecatalogue.api_gateway.fakes.TestData
import com.moviecatalogue.api_gateway.service.MovieService
import com.moviecatalogue.catalogue.v1.MovieCreditRole
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.graphql.test.autoconfigure.GraphQlTest
import org.springframework.context.annotation.Import
import org.springframework.graphql.test.tester.GraphQlTester
import kotlin.test.assertEquals
import kotlin.test.assertFalse

@GraphQlTest(controllers = [MovieController::class, PersonController::class, CreditController::class])
@Import(FakeGrpcConfig::class, GrpcExceptionResolver::class, MovieService::class)
class CreditControllerTest {
    @Autowired
    lateinit var graphQlTester: GraphQlTester

    @Autowired
    lateinit var fakeMovies: FakeMovieService

    @Autowired
    lateinit var fakePeople: FakePersonService

    @Autowired
    lateinit var fakeCredits: FakeMovieCreditService

    private val arrival = TestData.movie("m1", "Arrival")
    private val amy = TestData.person("p1", "Amy Adams")
    private val denis = TestData.person("p2", "Denis Villeneuve")

    @BeforeEach
    fun setUp() {
        fakeMovies.reset()
        fakePeople.reset()
        fakeCredits.reset()
        fakeMovies.movies = mapOf("m1" to arrival)
        fakePeople.people = mapOf("p1" to amy)
    }

    @Nested
    inner class MovieCredits {
        @Test
        fun `should return cast and crew with their people`() {
            fakeCredits.creditsByMovie = mapOf(
                "m1" to listOf(
                    TestData.credit(
                        "c1",
                        "m1",
                        "p1",
                        MovieCreditRole.MOVIE_CREDIT_ROLE_ACTOR,
                        "Louise Banks",
                        person = amy
                    ),
                    TestData.credit("c2", "m1", "p2", MovieCreditRole.MOVIE_CREDIT_ROLE_DIRECTOR, person = denis),
                ),
            )

            val response = graphQlTester.document(
                "{ movie(id: \"m1\") { credits { role characterName person { name } } } }",
            ).execute()

            response.path("movie.credits[*].role").entityList(String::class.java)
                .containsExactly("ACTOR", "DIRECTOR")
            response.path("movie.credits[0].characterName").entity(String::class.java).isEqualTo("Louise Banks")
            response.path("movie.credits[1].characterName").valueIsNull()
            response.path("movie.credits[1].person.name").entity(String::class.java)
                .isEqualTo("Denis Villeneuve")
        }

        @Test
        fun `should not filter by role when none is given`() {
            graphQlTester.document("{ movie(id: \"m1\") { credits { id } } }").execute()

            assertFalse(fakeCredits.lastListMovieCreditsRequest!!.hasRole())
        }

        @Test
        fun `should forward the role filter`() {
            graphQlTester.document("{ movie(id: \"m1\") { credits(role: ACTOR) { id } } }").execute()

            val request = fakeCredits.lastListMovieCreditsRequest!!
            assertEquals("m1", request.movieId)
            assertEquals(MovieCreditRole.MOVIE_CREDIT_ROLE_ACTOR, request.role)
        }

        @Test
        fun `should return an empty list for a movie without credits`() {
            graphQlTester.document("{ movie(id: \"m1\") { credits { id } } }")
                .execute()
                .path("movie.credits").entityList(Any::class.java).hasSize(0)
        }
    }

    @Nested
    inner class PersonCredits {
        @Test
        fun `should return a filmography with movies`() {
            fakeCredits.creditsByPerson = mapOf(
                "p1" to listOf(
                    TestData.credit(
                        "c1",
                        "m1",
                        "p1",
                        MovieCreditRole.MOVIE_CREDIT_ROLE_ACTOR,
                        "Louise Banks",
                        movie = arrival
                    ),
                ),
            )

            val response = graphQlTester.document(
                "{ person(id: \"p1\") { credits { role characterName movie { title status } } } }",
            ).execute()

            response.path("person.credits[0].role").entity(String::class.java).isEqualTo("ACTOR")
            response.path("person.credits[0].characterName").entity(String::class.java).isEqualTo("Louise Banks")
            response.path("person.credits[0].movie.title").entity(String::class.java).isEqualTo("Arrival")
            response.path("person.credits[0].movie.status").entity(String::class.java).isEqualTo("AIRING")
        }

        @Test
        fun `should return an empty filmography`() {
            graphQlTester.document("{ person(id: \"p1\") { credits { id } } }")
                .execute()
                .path("person.credits").entityList(Any::class.java).hasSize(0)
        }
    }
}