package com.moviecatalogue.catalogue_service.grpc

import com.moviecatalogue.catalogue_service.exception.AlreadyExistsException
import com.moviecatalogue.catalogue_service.exception.FailedPreconditionException
import com.moviecatalogue.catalogue_service.exception.InvalidInputException
import com.moviecatalogue.catalogue_service.exception.NotFoundException
import io.grpc.Status
import io.grpc.StatusRuntimeException
import io.grpc.stub.StreamObserver
import org.slf4j.LoggerFactory

private val log = LoggerFactory.getLogger("CommonGrpcReply")

fun <T> reply(observer: StreamObserver<T>, block: () -> T) {
    val response = try {
        block()
    } catch (e: Exception) {
        observer.onError(e.toStatusException())
        return
    }
    observer.onNext(response)
    observer.onCompleted()
}

internal fun Exception.toStatusException(): StatusRuntimeException = when (this) {
    is AlreadyExistsException -> Status.ALREADY_EXISTS.withDescription(message).asRuntimeException()
    is InvalidInputException -> Status.INVALID_ARGUMENT.withDescription(message).asRuntimeException()
    is NotFoundException -> Status.NOT_FOUND.withDescription(message).asRuntimeException()
    is FailedPreconditionException -> Status.FAILED_PRECONDITION.withDescription(message).asRuntimeException()
    else -> {
        log.error("Unexpected error while handling gRPC call", this)
        Status.INTERNAL.withDescription("internal error").asRuntimeException()
    }
}