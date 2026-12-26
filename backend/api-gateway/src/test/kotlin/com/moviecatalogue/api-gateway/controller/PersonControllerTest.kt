package com.moviecatalogue.api_gateway.controller

import com.moviecatalogue.api_gateway.error.GrpcExceptionResolver
import com.moviecatalogue.api_gateway.fakes.FakeGrpcConfig
import com.moviecatalogue.api_gateway.fakes.FakePersonService
import com.moviecatalogue.api_gateway.fakes.TestData
import com.moviecatalogue.catalogue.v1.ListPeopleResponse
import com.moviecatalogue.catalogue.v1.MovieCreditRole
import com.moviecatalogue.catalogue.v1.PageInfo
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

@GraphQlTest(controllers = [PersonController::class])
@Import(FakeGrpcConfig::class, GrpcExceptionResolver::class)
class PersonControllerTest {
    @Autowired
    lateinit var graphQlTester: GraphQlTester

    @Autowired
    lateinit var fakePeople: FakePersonService

    @BeforeEach
    fun setUp() {
        fakePeople.reset()
    }

    @Nested
    inner class SinglePerson {
        @Test
        fun `should return a person with all fields`() {
            fakePeople.people = mapOf(
                "p1" to TestData.person("p1", "Amy Adams", birthDate = "1974-08-20", description = "Actress"),
            )

            val response = graphQlTester.document(
                "{ person(id: \"p1\") { name birthDate description } }",
            ).execute()

            response.path("person.name").entity(String::class.java).isEqualTo("Amy Adams")
            response.path("person.birthDate").entity(String::class.java).isEqualTo("1974-08-20")
            response.path("person.description").entity(String::class.java).isEqualTo("Actress")
        }

        @Test
        fun `should map absent optional fields to null`() {
            fakePeople.people = mapOf("p1" to TestData.person("p1", "Amy Adams"))

            val response = graphQlTester.document(
                "{ person(id: \"p1\") { name birthDate description } }",
            ).execute()

            response.path("person.birthDate").valueIsNull()
            response.path("person.description").valueIsNull()
        }

        @Test
        fun `should translate not found into a graphql error`() {
            graphQlTester.document("{ person(id: \"missing\") { name } }")
                .execute()
                .errors()
                .satisfy { errors ->
                    assertEquals(1, errors.size)
                    assertEquals("person not found", errors[0].message)
                    assertEquals("NOT_FOUND", errors[0].extensions["code"])
                }
        }
    }

    @Nested
    inner class ListPeople {
        @Test
        fun `should send default paging and no role filter`() {
            graphQlTester.document("{ people { items { id } } }").execute()

            val request = fakePeople.lastListPeopleRequest!!
            assertEquals(0, request.page.page)
            assertEquals(0, request.page.size)
            assertFalse(request.hasRole())
        }

        @Test
        fun `should forward paging and role filter`() {
            graphQlTester.document("{ people(page: 1, size: 5, role: DIRECTOR) { items { id } } }").execute()

            val request = fakePeople.lastListPeopleRequest!!
            assertEquals(1, request.page.page)
            assertEquals(5, request.page.size)
            assertEquals(MovieCreditRole.MOVIE_CREDIT_ROLE_DIRECTOR, request.role)
        }

        @Test
        fun `should return items and page info`() {
            fakePeople.listPeopleResponse = ListPeopleResponse.newBuilder()
                .addPeople(TestData.person("p1", "Amy Adams"))
                .addPeople(TestData.person("p2", "Denis Villeneuve"))
                .setPageInfo(PageInfo.newBuilder().setPage(0).setSize(10).setTotalItems(2).setTotalPages(1))
                .build()

            val response = graphQlTester.document(
                "{ people { items { name } pageInfo { totalItems totalPages } } }",
            ).execute()

            response.path("people.items[*].name").entityList(String::class.java)
                .containsExactly("Amy Adams", "Denis Villeneuve")
            response.path("people.pageInfo.totalItems").entity(Int::class.java).isEqualTo(2)
        }

        @Test
        fun `should return an empty page`() {
            graphQlTester.document("{ people { items { id } } }")
                .execute()
                .path("people.items").entityList(Any::class.java).hasSize(0)
        }
    }

    @Nested
    inner class CreatePerson {
        @Test
        fun `should create a person with all fields`() {
            val response = create(input(birthDate = "1974-08-20", description = "Actress"))

            response.path("createPerson.name").entity(String::class.java).isEqualTo("Amy Adams")
            response.path("createPerson.birthDate").entity(String::class.java).isEqualTo("1974-08-20")

            val request = fakePeople.lastCreateRequest!!
            assertEquals("Amy Adams", request.name)
            assertEquals("1974-08-20", request.birthDate)
            assertEquals("Actress", request.description)
        }

        @Test
        fun `should not send optional fields that are absent`() {
            val response = create(input())

            response.path("createPerson.birthDate").valueIsNull()
            val request = fakePeople.lastCreateRequest!!
            assertFalse(request.hasBirthDate())
            assertFalse(request.hasDescription())
        }

        @Test
        fun `should translate a rejected person into a graphql error`() {
            fakePeople.createFailWith = Status.INVALID_ARGUMENT.withDescription("birth_date must not be in the future")

            assertError(
                create(input(birthDate = "2999-01-01")),
                "INVALID_INPUT",
                "birth_date must not be in the future"
            )
        }
    }

    @Nested
    inner class UpdatePerson {
        @BeforeEach
        fun existingPerson() {
            fakePeople.people = mapOf(
                "p1" to TestData.person("p1", "Amy Adams", birthDate = "1974-08-20", description = "Actress"),
            )
        }

        @Test
        fun `should replace the person and forward the id`() {
            val response = update("p1", input(name = "Amy L. Adams", birthDate = "1974-08-20"))

            response.path("updatePerson.name").entity(String::class.java).isEqualTo("Amy L. Adams")
            assertEquals("p1", fakePeople.lastUpdateRequest!!.id)
        }

        @Test
        fun `should clear optional fields that are left out`() {
            val response = update("p1", input(name = "Amy Adams"))

            response.path("updatePerson.birthDate").valueIsNull()
            response.path("updatePerson.description").valueIsNull()
            assertFalse(fakePeople.lastUpdateRequest!!.hasBirthDate())
        }

        @Test
        fun `should fail with not found for an unknown person`() {
            assertError(update("missing", input()), "NOT_FOUND", "person not found")
        }
    }

    @Nested
    inner class DeletePerson {
        @Test
        fun `should delete the person and return the id`() {
            fakePeople.people = mapOf("p1" to TestData.person("p1", "Amy Adams"))

            val response = delete("p1")

            response.path("deletePerson").entity(String::class.java).isEqualTo("p1")
            assertEquals(listOf("p1"), fakePeople.deletedIds)
        }

        @Test
        fun `should explain why a credited person cannot be deleted`() {
            fakePeople.people = mapOf("p1" to TestData.person("p1", "Amy Adams"))
            fakePeople.deleteFailWith =
                Status.FAILED_PRECONDITION.withDescription("person is still credited in a movie")

            assertError(delete("p1"), "FAILED_PRECONDITION", "person is still credited in a movie")
            assertTrue(fakePeople.deletedIds.isEmpty())
        }

        @Test
        fun `should fail with not found for an unknown person`() {
            assertError(delete("missing"), "NOT_FOUND", "person not found")
        }
    }

    private fun input(
        name: String = "Amy Adams",
        birthDate: String? = null,
        description: String? = null,
    ): Map<String, Any?> = mapOf(
        "name" to name,
        "birthDate" to birthDate,
        "description" to description,
    )

    private fun create(input: Map<String, Any?>) =
        graphQlTester.document(
            "mutation(\$input: PersonInput!) { createPerson(input: \$input) { id name birthDate description } }",
        ).variable("input", input).execute()

    private fun update(id: String, input: Map<String, Any?>) =
        graphQlTester.document(
            "mutation(\$id: ID!, \$input: PersonInput!) { updatePerson(id: \$id, input: \$input) { id name birthDate description } }",
        ).variable("id", id).variable("input", input).execute()

    private fun delete(id: String) =
        graphQlTester.document("mutation(\$id: ID!) { deletePerson(id: \$id) }")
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