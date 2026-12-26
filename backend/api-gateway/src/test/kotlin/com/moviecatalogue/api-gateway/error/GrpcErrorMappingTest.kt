package com.moviecatalogue.api_gateway.error

import io.grpc.Status
import org.junit.jupiter.api.Test
import org.springframework.graphql.execution.ErrorType
import kotlin.test.assertEquals

class GrpcErrorMappingTest {
    @Test
    fun `should pass through the message for invalid input`() {
        val error = Status.INVALID_ARGUMENT.withDescription("title is required").toGatewayError()

        assertEquals(ErrorType.BAD_REQUEST, error.type)
        assertEquals("INVALID_INPUT", error.code)
        assertEquals("title is required", error.message)
    }

    @Test
    fun `should map not found`() {
        val error = Status.NOT_FOUND.withDescription("movie not found").toGatewayError()

        assertEquals(ErrorType.NOT_FOUND, error.type)
        assertEquals("NOT_FOUND", error.code)
        assertEquals("movie not found", error.message)
    }

    @Test
    fun `should map failed precondition`() {
        val error = Status.FAILED_PRECONDITION.withDescription("person is still credited").toGatewayError()

        assertEquals(ErrorType.BAD_REQUEST, error.type)
        assertEquals("FAILED_PRECONDITION", error.code)
        assertEquals("person is still credited", error.message)
    }

    @Test
    fun `should map already exists`() {
        val error = Status.ALREADY_EXISTS.withDescription("credit already exists").toGatewayError()

        assertEquals(ErrorType.BAD_REQUEST, error.type)
        assertEquals("ALREADY_EXISTS", error.code)
        assertEquals("credit already exists", error.message)
    }

    @Test
    fun `should use a default message when the description is missing`() {
        val error = Status.NOT_FOUND.toGatewayError()

        assertEquals("not found", error.message)
    }

    @Test
    fun `should hide details when a service is unavailable`() {
        val error = Status.UNAVAILABLE.withDescription("connection refused: catalogue-service:9091").toGatewayError()

        assertEquals(ErrorType.INTERNAL_ERROR, error.type)
        assertEquals("SERVICE_UNAVAILABLE", error.code)
        assertEquals("service temporarily unavailable", error.message)
    }

    @Test
    fun `should hide details for unexpected statuses`() {
        val error = Status.INTERNAL.withDescription("NullPointerException at Foo.kt:12").toGatewayError()

        assertEquals(ErrorType.INTERNAL_ERROR, error.type)
        assertEquals("INTERNAL", error.code)
        assertEquals("internal error", error.message)
    }
}