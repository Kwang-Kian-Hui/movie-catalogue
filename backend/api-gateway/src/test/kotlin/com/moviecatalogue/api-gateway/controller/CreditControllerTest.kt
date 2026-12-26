package com.moviecatalogue.api_gateway.controller

import com.moviecatalogue.api_gateway.error.GrpcExceptionResolver
import com.moviecatalogue.api_gateway.fakes.FakeGrpcConfig
import com.moviecatalogue.api_gateway.fakes.FakeMovieCreditService
import com.moviecatalogue.api_gateway.fakes.FakeMovieService
import com.moviecatalogue.api_gateway.fakes.FakePersonService
import com.moviecatalogue.api_gateway.fakes.TestData
import com.moviecatalogue.api_gateway.service.MovieService
import com.moviecatalogue.catalogue.v1.MovieCreditRole
import io.grpc.Status
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.graphql.test.autoconfigure.GraphQlTest
import org.springframework.context.annotation.Import
import org.springframework.graphql.test.tester.GraphQlTester
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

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

    @Nested
    inner class AddCredit {
        @Test
        fun `should add an actor with a character name`() {
            val response = add(role = "ACTOR", characterName = "Louise Banks")

            response.path("addMovieCredit.id").entity(String::class.java).isEqualTo("new-c1")
            response.path("addMovieCredit.role").entity(String::class.java).isEqualTo("ACTOR")
            response.path("addMovieCredit.characterName").entity(String::class.java).isEqualTo("Louise Banks")

            val request = fakeCredits.lastAddRequest!!
            assertEquals("m1", request.movieId)
            assertEquals("p1", request.personId)
            assertEquals(MovieCreditRole.MOVIE_CREDIT_ROLE_ACTOR, request.role)
            assertEquals("Louise Banks", request.characterName)
        }

        @Test
        fun `should not send a character name when none is given`() {
            val response = add(role = "DIRECTOR")

            response.path("addMovieCredit.characterName").valueIsNull()
            assertFalse(fakeCredits.lastAddRequest!!.hasCharacterName())
        }

        @Test
        fun `should return the movie and person ids`() {
            val response = add(role = "WRITER")

            response.path("addMovieCredit.movieId").entity(String::class.java).isEqualTo("m1")
            response.path("addMovieCredit.personId").entity(String::class.java).isEqualTo("p1")
        }

        @Test
        fun `should report a duplicate credit`() {
            fakeCredits.failWith = Status.ALREADY_EXISTS.withDescription("credit already exists")

            assertError(add(role = "ACTOR", characterName = "Louise Banks"), "ALREADY_EXISTS", "credit already exists")
        }

        @Test
        fun `should report an unknown movie or person`() {
            fakeCredits.failWith = Status.NOT_FOUND.withDescription("movie not found")

            assertError(add(role = "ACTOR"), "NOT_FOUND", "movie not found")
        }

        @Test
        fun `should report a character name on a non actor role`() {
            fakeCredits.failWith =
                Status.INVALID_ARGUMENT.withDescription("character name is only allowed for actors")

            assertError(
                add(role = "DIRECTOR", characterName = "Someone"),
                "INVALID_INPUT",
                "character name is only allowed for actors",
            )
        }
    }

    @Nested
    inner class UpdateCredit {
        @Test
        fun `should forward the id, role and character name`() {
            val response = update("c1", role = "ACTOR", characterName = "Dr. Banks")

            response.path("updateMovieCredit.characterName").entity(String::class.java).isEqualTo("Dr. Banks")

            val request = fakeCredits.lastUpdateRequest!!
            assertEquals("c1", request.id)
            assertEquals(MovieCreditRole.MOVIE_CREDIT_ROLE_ACTOR, request.role)
            assertEquals("Dr. Banks", request.characterName)
        }

        @Test
        fun `should clear the character name when it is left out`() {
            val response = update("c1", role = "DIRECTOR")

            response.path("updateMovieCredit.characterName").valueIsNull()
            assertFalse(fakeCredits.lastUpdateRequest!!.hasCharacterName())
        }

        @Test
        fun `should fail with not found for an unknown credit`() {
            fakeCredits.failWith = Status.NOT_FOUND.withDescription("credit not found")

            assertError(update("missing", role = "ACTOR"), "NOT_FOUND", "credit not found")
        }
    }

    @Nested
    inner class DeleteCredit {
        @Test
        fun `should delete the credit and return the id`() {
            val response = delete("c1")

            response.path("deleteMovieCredit").entity(String::class.java).isEqualTo("c1")
            assertEquals(listOf("c1"), fakeCredits.deletedIds)
        }

        @Test
        fun `should fail with not found for an unknown credit`() {
            fakeCredits.failWith = Status.NOT_FOUND.withDescription("credit not found")

            assertError(delete("missing"), "NOT_FOUND", "credit not found")
            assertTrue(fakeCredits.deletedIds.isEmpty())
        }
    }

    private fun add(role: String, characterName: String? = null) =
        graphQlTester.document(
            """
            mutation(${'$'}characterName: String) {
              addMovieCredit(movieId: "m1", personId: "p1", role: $role, characterName: ${'$'}characterName) {
                id movieId personId role characterName
              }
            }
            """.trimIndent(),
        ).variable("characterName", characterName).execute()

    private fun update(id: String, role: String, characterName: String? = null) =
        graphQlTester.document(
            """
            mutation(${'$'}id: ID!, ${'$'}characterName: String) {
              updateMovieCredit(id: ${'$'}id, role: $role, characterName: ${'$'}characterName) {
                id role characterName
              }
            }
            """.trimIndent(),
        ).variable("id", id).variable("characterName", characterName).execute()

    private fun delete(id: String) =
        graphQlTester.document("mutation(\$id: ID!) { deleteMovieCredit(id: \$id) }")
            .variable("id", id)
            .execute()

    private fun assertError(response: GraphQlTester.Response, code: String, message: String) {
        response.errors().satisfy { errors ->
            assertEquals(1, errors.size)
            assertEquals(message, errors[0].message)
            assertEquals(code, errors[0].extensions["code"])
        }
    }
}