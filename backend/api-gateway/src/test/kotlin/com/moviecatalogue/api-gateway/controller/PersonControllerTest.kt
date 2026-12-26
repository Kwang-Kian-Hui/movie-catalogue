package com.moviecatalogue.api_gateway.controller

import com.moviecatalogue.api_gateway.error.GrpcExceptionResolver
import com.moviecatalogue.api_gateway.fakes.FakeGrpcConfig
import com.moviecatalogue.api_gateway.fakes.FakePersonService
import com.moviecatalogue.api_gateway.fakes.TestData
import com.moviecatalogue.catalogue.v1.ListPeopleResponse
import com.moviecatalogue.catalogue.v1.MovieCreditRole
import com.moviecatalogue.catalogue.v1.PageInfo
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.graphql.test.autoconfigure.GraphQlTest
import org.springframework.context.annotation.Import
import org.springframework.graphql.test.tester.GraphQlTester
import kotlin.test.assertEquals
import kotlin.test.assertFalse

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
}