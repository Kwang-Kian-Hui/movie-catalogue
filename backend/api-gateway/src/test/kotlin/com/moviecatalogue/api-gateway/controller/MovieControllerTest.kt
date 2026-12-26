package com.moviecatalogue.api_gateway.controller

import com.google.protobuf.Timestamp
import com.moviecatalogue.api_gateway.error.GrpcExceptionResolver
import com.moviecatalogue.api_gateway.fakes.FakeGrpcConfig
import com.moviecatalogue.api_gateway.fakes.FakeMovieService
import com.moviecatalogue.catalogue.v1.Genre
import com.moviecatalogue.catalogue.v1.ListMoviesResponse
import com.moviecatalogue.catalogue.v1.Movie
import com.moviecatalogue.catalogue.v1.MovieSortField
import com.moviecatalogue.catalogue.v1.MovieStatus
import com.moviecatalogue.catalogue.v1.PageInfo
import com.moviecatalogue.catalogue.v1.SortDirection
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.graphql.test.autoconfigure.GraphQlTest
import org.springframework.context.annotation.Import
import org.springframework.graphql.test.tester.GraphQlTester
import kotlin.test.assertEquals
import kotlin.test.assertFalse

@GraphQlTest(controllers = [MovieController::class])
@Import(FakeGrpcConfig::class, GrpcExceptionResolver::class)
class MovieControllerTest {
    @Autowired
    lateinit var graphQlTester: GraphQlTester

    @Autowired
    lateinit var fakeMovies: FakeMovieService

    @BeforeEach
    fun setUp() {
        fakeMovies.reset()
    }

    @Nested
    inner class Genres {

        @Test
        fun `should return genres from the catalogue`() {
            fakeMovies.genres = listOf(genre("g1", "Action"), genre("g2", "Drama"))

            graphQlTester.document("{ genres { id name } }")
                .execute()
                .path("genres[*].name").entityList(String::class.java).containsExactly("Action", "Drama")
        }

        @Test
        fun `should return an empty list when there are no genres`() {
            graphQlTester.document("{ genres { id } }")
                .execute()
                .path("genres").entityList(Any::class.java).hasSize(0)
        }
    }

    @Nested
    inner class SingleMovie {

        @Test
        fun `should map optional fields to null when absent`() {
            fakeMovies.movies = mapOf("m1" to movie("m1", "Arrival"))

            val response = graphQlTester.document(
                "{ movie(id: \"m1\") { title description duration releaseDate movieArtId artUrl } }",
            ).execute()

            response.path("movie.title").entity(String::class.java).isEqualTo("Arrival")
            response.path("movie.description").valueIsNull()
            response.path("movie.duration").valueIsNull()
            response.path("movie.releaseDate").valueIsNull()
            response.path("movie.movieArtId").valueIsNull()
            response.path("movie.artUrl").valueIsNull()
        }

        @Test
        fun `should resolve the art url through the media service`() {
            fakeMovies.movies = mapOf("m1" to movie("m1", "Arrival", artId = "art-1"))

            graphQlTester.document("{ movie(id: \"m1\") { movieArtId artUrl } }")
                .execute()
                .path("movie.artUrl").entity(String::class.java).isEqualTo("http://art.test/movie-art/art-1")
        }

        @Test
        fun `should map status, genres and timestamps`() {
            fakeMovies.movies = mapOf(
                "m1" to movie("m1", "Arrival", genres = listOf(genre("g1", "Sci-Fi"))),
            )

            val response = graphQlTester.document(
                "{ movie(id: \"m1\") { status genres { name } createdAt } }",
            ).execute()

            response.path("movie.status").entity(String::class.java).isEqualTo("AIRING")
            response.path("movie.genres[0].name").entity(String::class.java).isEqualTo("Sci-Fi")
            response.path("movie.createdAt").entity(String::class.java).isEqualTo("2023-11-14T22:13:20.500Z")
        }

        @Test
        fun `should translate not found into a graphql error`() {
            graphQlTester.document("{ movie(id: \"missing\") { title } }")
                .execute()
                .errors()
                .satisfy { errors ->
                    assertEquals(1, errors.size)
                    assertEquals("movie not found", errors[0].message)
                    assertEquals("NOT_FOUND", errors[0].extensions["code"])
                }
        }
    }

    @Nested
    inner class ListMovies {

        @Test
        fun `should send default paging and sorting to the catalogue`() {
            graphQlTester.document("{ movies { items { id } } }").execute()

            val request = fakeMovies.lastListMoviesRequest!!
            assertEquals(0, request.page.page)
            assertEquals(0, request.page.size)
            assertEquals(MovieSortField.MOVIE_SORT_FIELD_RELEASE_DATE, request.sortField)
            assertEquals(SortDirection.SORT_DIRECTION_DESC, request.sortDirection)
            assertFalse(request.hasGenreId())
            assertFalse(request.hasStatus())
        }

        @Test
        fun `should forward explicit paging, sorting and filters`() {
            graphQlTester.document(
                """
                { movies(page: 2, size: 5, sortField: TITLE, sortDirection: ASC, genreId: "g1", status: ENDED) {
                    items { id }
                } }
                """.trimIndent(),
            ).execute()

            val request = fakeMovies.lastListMoviesRequest!!
            assertEquals(2, request.page.page)
            assertEquals(5, request.page.size)
            assertEquals(MovieSortField.MOVIE_SORT_FIELD_TITLE, request.sortField)
            assertEquals(SortDirection.SORT_DIRECTION_ASC, request.sortDirection)
            assertEquals("g1", request.genreId)
            assertEquals(MovieStatus.MOVIE_STATUS_ENDED, request.status)
        }

        @Test
        fun `should return items and page info`() {
            fakeMovies.listMoviesResponse = ListMoviesResponse.newBuilder()
                .addMovies(movie("m1", "Arrival"))
                .addMovies(movie("m2", "Dune"))
                .setPageInfo(PageInfo.newBuilder().setPage(0).setSize(10).setTotalItems(11).setTotalPages(2))
                .build()

            val response = graphQlTester.document(
                "{ movies { items { title } pageInfo { page size totalItems totalPages } } }",
            ).execute()

            response.path("movies.items[*].title").entityList(String::class.java).containsExactly("Arrival", "Dune")
            response.path("movies.pageInfo.totalItems").entity(Int::class.java).isEqualTo(11)
            response.path("movies.pageInfo.totalPages").entity(Int::class.java).isEqualTo(2)
        }

        @Test
        fun `should return an empty page`() {
            graphQlTester.document("{ movies { items { id } pageInfo { totalItems } } }")
                .execute()
                .path("movies.items").entityList(Any::class.java).hasSize(0)
        }
    }

    private fun genre(id: String, name: String): Genre =
        Genre.newBuilder().setId(id).setName(name).build()

    private fun movie(
        id: String,
        title: String,
        artId: String? = null,
        genres: List<Genre> = emptyList(),
    ): Movie {
        val timestamp = Timestamp.newBuilder().setSeconds(1_700_000_000).setNanos(500_000_000).build()
        val builder = Movie.newBuilder()
            .setId(id)
            .setTitle(title)
            .setStatus(MovieStatus.MOVIE_STATUS_AIRING)
            .addAllGenres(genres)
            .setCreatedAt(timestamp)
            .setUpdatedAt(timestamp)
        artId?.let { builder.setMovieArtId(it) }
        return builder.build()
    }
}