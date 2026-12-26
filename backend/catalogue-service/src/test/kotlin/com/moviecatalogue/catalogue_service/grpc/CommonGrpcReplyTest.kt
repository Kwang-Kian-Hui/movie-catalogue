package com.moviecatalogue.catalogue_service.grpc

import com.moviecatalogue.catalogue_service.exception.AlreadyExistsException
import com.moviecatalogue.catalogue_service.exception.FailedPreconditionException
import com.moviecatalogue.catalogue_service.exception.InvalidInputException
import com.moviecatalogue.catalogue_service.exception.NotFoundException
import com.moviecatalogue.catalogue_service.fakes.RecordingObserver
import io.grpc.Status
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CommonGrpcReplyTest {
    private val observer = RecordingObserver<String>()
    private fun codeOf(observer: RecordingObserver<*>) = Status.fromThrowable(observer.error).code

    @Test
    fun `should send the value and complete when the block succeeds`() {
        reply(observer) { "ok" }

        assertEquals(listOf("ok"), observer.values)
        assertTrue(observer.completed)
        assertNull(observer.error)
    }

    @Test
    fun `should map invalid input to INVALID_ARGUMENT with its message`() {
        reply(observer) { throw InvalidInputException("title must not be blank") }

        assertEquals(Status.Code.INVALID_ARGUMENT, codeOf(observer))
        assertEquals("title must not be blank", Status.fromThrowable(observer.error).description)
    }

    @Test
    fun `should map not found to NOT_FOUND`() {
        reply(observer) { throw NotFoundException("movie not found") }

        assertEquals(Status.Code.NOT_FOUND, codeOf(observer))
    }

    @Test
    fun `should map failed precondition to FAILED_PRECONDITION`() {
        reply(observer) { throw FailedPreconditionException("person still has credits") }

        assertEquals(Status.Code.FAILED_PRECONDITION, codeOf(observer))
    }

    @Test
    fun `should hide the details of an unexpected error behind INTERNAL`() {
        reply(observer) { throw IllegalStateException("connection to 10.0.0.5 refused") }

        assertEquals(Status.Code.INTERNAL, codeOf(observer))
        assertEquals("internal error", Status.fromThrowable(observer.error).description)
    }

    @Test
    fun `should not send a value or complete when the block fails`() {
        reply(observer) { throw NotFoundException("movie not found") }

        assertTrue(observer.values.isEmpty())
        assertFalse(observer.completed)
    }
    
    @Test
    fun `should map already exists to ALREADY_EXISTS`() {
        reply(observer) { throw AlreadyExistsException("credit already exists") }

        assertEquals(Status.Code.ALREADY_EXISTS, codeOf(observer))
    }
}