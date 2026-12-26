package com.moviecatalogue.api_gateway.controller

import com.google.protobuf.Timestamp
import com.moviecatalogue.api_gateway.error.GrpcExceptionResolver
import com.moviecatalogue.api_gateway.fakes.FakeGrpcConfig
import com.moviecatalogue.api_gateway.fakes.FakeMediaService
import com.moviecatalogue.api_gateway.fakes.FakeMovieService
import com.moviecatalogue.api_gateway.fakes.TestData
import com.moviecatalogue.api_gateway.service.MovieService
import com.moviecatalogue.catalogue.v1.Genre
import com.moviecatalogue.catalogue.v1.ListMoviesResponse
import com.moviecatalogue.catalogue.v1.Movie
import com.moviecatalogue.catalogue.v1.MovieSortField
import com.moviecatalogue.catalogue.v1.MovieStatus
import com.moviecatalogue.catalogue.v1.PageInfo
import com.moviecatalogue.catalogue.v1.SortDirection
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
import kotlin.test.assertNull
import kotlin.test.assertTrue

@GraphQlTest(controllers = [MovieController::class])
@Import(FakeGrpcConfig::class, GrpcExceptionResolver::class, MovieService::class)
class MovieControllerTest {
    @Autowired
    lateinit var graphQlTester: GraphQlTester

    @Autowired
    lateinit var fakeMovies: FakeMovieService
    
    @Autowired
    lateinit var fakeMedia: FakeMediaService

    @BeforeEach
    fun setUp() {
        fakeMovies.reset()
        fakeMedia.reset()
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
    
    @Nested
    inner class CreateMovie {
        @Test
        fun `should create a movie without artwork and skip the media service`() {
            val response = create(input(title = "Arrival", genreIds = listOf("g1", "g2")))

            response.path("createMovie.title").entity(String::class.java).isEqualTo("Arrival")
            response.path("createMovie.movieArtId").valueIsNull()

            val request = fakeMovies.lastCreateRequest!!
            assertEquals("Arrival", request.title)
            assertEquals(MovieStatus.MOVIE_STATUS_AIRING, request.status)
            assertEquals(listOf("g1", "g2"), request.genreIdsList)
            assertFalse(request.hasMovieArtId())
            assertTrue(fakeMedia.confirmedArtIds.isEmpty())
        }

        @Test
        fun `should confirm the artwork before saving the movie`() {
            val response = create(input(artId = "art-1"))

            response.path("createMovie.movieArtId").entity(String::class.java).isEqualTo("art-1")
            response.path("createMovie.artUrl").entity(String::class.java)
                .isEqualTo("http://art.test/movie-art/art-1")
            assertEquals(listOf("art-1"), fakeMedia.confirmedArtIds)
            assertEquals("art-1", fakeMovies.lastCreateRequest!!.movieArtId)
        }

        @Test
        fun `should treat a blank art id as no artwork`() {
            create(input(artId = "  "))

            assertFalse(fakeMovies.lastCreateRequest!!.hasMovieArtId())
            assertTrue(fakeMedia.confirmedArtIds.isEmpty())
        }

        @Test
        fun `should not save the movie when the artwork cannot be confirmed`() {
            fakeMedia.confirmFailWith = Status.NOT_FOUND.withDescription("artwork was not uploaded")

            val response = create(input(artId = "art-1"))

            assertError(response, "NOT_FOUND", "artwork was not uploaded")
            assertNull(fakeMovies.lastCreateRequest)
        }

        @Test
        fun `should keep the uploaded artwork when the catalogue rejects the movie`() {
            fakeMovies.createFailWith = Status.INVALID_ARGUMENT.withDescription("title is required")

            val response = create(input(title = "", artId = "art-1"))

            assertError(response, "INVALID_INPUT", "title is required")
            assertTrue(fakeMedia.deletedArtIds.isEmpty())
        }
    }

    @Nested
    inner class UpdateMovie {
        @BeforeEach
        fun existingMovie() {
            fakeMovies.movies = mapOf("m1" to TestData.movie("m1", "Arrival", artId = "old-art"))
        }

        @Test
        fun `should replace the movie and forward the id`() {
            val response = update("m1", input(title = "Arrival 2", artId = "old-art"))

            response.path("updateMovie.title").entity(String::class.java).isEqualTo("Arrival 2")
            assertEquals("m1", fakeMovies.lastUpdateRequest!!.id)
        }

        @Test
        fun `should not touch the media service when the artwork is unchanged`() {
            update("m1", input(artId = "old-art"))

            assertTrue(fakeMedia.confirmedArtIds.isEmpty())
            assertTrue(fakeMedia.deletedArtIds.isEmpty())
        }

        @Test
        fun `should confirm the new artwork and delete the old one`() {
            update("m1", input(artId = "new-art"))

            assertEquals(listOf("new-art"), fakeMedia.confirmedArtIds)
            assertEquals(listOf("old-art"), fakeMedia.deletedArtIds)
        }

        @Test
        fun `should delete the old artwork when it is removed`() {
            val response = update("m1", input(artId = null))

            response.path("updateMovie.movieArtId").valueIsNull()
            assertTrue(fakeMedia.confirmedArtIds.isEmpty())
            assertEquals(listOf("old-art"), fakeMedia.deletedArtIds)
        }

        @Test
        fun `should keep the old artwork when the new one cannot be confirmed`() {
            fakeMedia.confirmFailWith = Status.NOT_FOUND.withDescription("artwork was not uploaded")

            val response = update("m1", input(artId = "new-art"))

            assertError(response, "NOT_FOUND", "artwork was not uploaded")
            assertNull(fakeMovies.lastUpdateRequest)
            assertTrue(fakeMedia.deletedArtIds.isEmpty())
        }

        @Test
        fun `should still succeed when the old artwork cannot be deleted`() {
            fakeMedia.deleteFailWith = Status.UNAVAILABLE.withDescription("storage down")

            val response = update("m1", input(title = "Arrival 2", artId = "new-art"))

            response.path("updateMovie.title").entity(String::class.java).isEqualTo("Arrival 2")
        }

        @Test
        fun `should fail with not found for an unknown movie before touching the media service`() {
            val response = update("missing", input(artId = "new-art"))

            assertError(response, "NOT_FOUND", "movie not found")
            assertTrue(fakeMedia.confirmedArtIds.isEmpty())
        }
    }

    @Nested
    inner class DeleteMovie {
        @Test
        fun `should delete the movie and its artwork`() {
            fakeMovies.movies = mapOf("m1" to TestData.movie("m1", "Arrival", artId = "old-art"))

            val response = delete("m1")

            response.path("deleteMovie").entity(String::class.java).isEqualTo("m1")
            assertEquals(listOf("old-art"), fakeMedia.deletedArtIds)
        }

        @Test
        fun `should not call the media service for a movie without artwork`() {
            fakeMovies.movies = mapOf("m1" to TestData.movie("m1", "Arrival"))

            delete("m1")

            assertTrue(fakeMedia.deletedArtIds.isEmpty())
        }

        @Test
        fun `should still succeed when the artwork cannot be deleted`() {
            fakeMovies.movies = mapOf("m1" to TestData.movie("m1", "Arrival", artId = "old-art"))
            fakeMedia.deleteFailWith = Status.UNAVAILABLE.withDescription("storage down")

            val response = delete("m1")

            response.path("deleteMovie").entity(String::class.java).isEqualTo("m1")
        }

        @Test
        fun `should fail with not found for an unknown movie`() {
            val response = delete("missing")

            assertError(response, "NOT_FOUND", "movie not found")
        }
    }

    private fun input(
        title: String = "Arrival",
        artId: String? = null,
        genreIds: List<String> = listOf("g1"),
    ): Map<String, Any?> = mapOf(
        "title" to title,
        "status" to "AIRING",
        "movieArtId" to artId,
        "genreIds" to genreIds,
    )

    private fun create(input: Map<String, Any?>) =
        graphQlTester.document(
            "mutation(\$input: MovieInput!) { createMovie(input: \$input) { id title movieArtId artUrl } }",
        ).variable("input", input).execute()

    private fun update(id: String, input: Map<String, Any?>) =
        graphQlTester.document(
            "mutation(\$id: ID!, \$input: MovieInput!) { updateMovie(id: \$id, input: \$input) { id title movieArtId } }",
        ).variable("id", id).variable("input", input).execute()

    private fun delete(id: String) =
        graphQlTester.document("mutation(\$id: ID!) { deleteMovie(id: \$id) }")
            .variable("id", id)
            .execute()

    private fun assertError(response: GraphQlTester.Response, code: String, message: String) {
        response.errors().satisfy { errors ->
            assertEquals(1, errors.size)
            assertEquals(message, errors[0].message)
            assertEquals(code, errors[0].extensions["code"])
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