package com.moviecatalogue.api_gateway.controller

import com.moviecatalogue.api_gateway.error.GrpcExceptionResolver
import com.moviecatalogue.api_gateway.fakes.FakeGrpcConfig
import com.moviecatalogue.api_gateway.fakes.FakeMediaService
import io.grpc.Status
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.graphql.test.autoconfigure.GraphQlTest
import org.springframework.context.annotation.Import
import org.springframework.graphql.test.tester.GraphQlTester
import kotlin.test.assertEquals

@GraphQlTest(controllers = [MediaController::class])
@Import(FakeGrpcConfig::class, GrpcExceptionResolver::class)
class MediaControllerTest {
    @Autowired
    lateinit var graphQlTester: GraphQlTester

    @Autowired
    lateinit var fakeMedia: FakeMediaService

    private val mutation = """
        mutation {
          createMovieArtUploadUrl(contentType: "image/png") {
            movieArtId uploadUrl expiresInSeconds
          }
        }
    """.trimIndent()

    @BeforeEach
    fun setUp() {
        fakeMedia.reset()
    }

    @Test
    fun `should return the upload details`() {
        val response = graphQlTester.document(mutation).execute()

        response.path("createMovieArtUploadUrl.movieArtId").entity(String::class.java).isEqualTo("art-new")
        response.path("createMovieArtUploadUrl.uploadUrl").entity(String::class.java)
            .isEqualTo("http://upload.test/movie-art/art-new")
        response.path("createMovieArtUploadUrl.expiresInSeconds").entity(Int::class.java).isEqualTo(300)
    }

    @Test
    fun `should forward the content type`() {
        graphQlTester.document(mutation).execute()

        assertEquals("image/png", fakeMedia.lastUploadContentType)
    }

    @Test
    fun `should translate an unsupported content type into a graphql error`() {
        fakeMedia.failWith = Status.INVALID_ARGUMENT.withDescription("unsupported content type")

        graphQlTester.document(mutation)
            .execute()
            .errors()
            .satisfy { errors ->
                assertEquals(1, errors.size)
                assertEquals("unsupported content type", errors[0].message)
                assertEquals("INVALID_INPUT", errors[0].extensions["code"])
            }
    }

    @Test
    fun `should hide details when the media service is unavailable`() {
        fakeMedia.failWith = Status.UNAVAILABLE.withDescription("connection refused: media-service:9092")

        graphQlTester.document(mutation)
            .execute()
            .errors()
            .satisfy { errors ->
                assertEquals(1, errors.size)
                assertEquals("service temporarily unavailable", errors[0].message)
                assertEquals("SERVICE_UNAVAILABLE", errors[0].extensions["code"])
            }
    }
}