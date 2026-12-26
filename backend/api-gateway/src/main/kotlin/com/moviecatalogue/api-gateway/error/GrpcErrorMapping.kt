package com.moviecatalogue.api_gateway.error

import com.moviecatalogue.api_gateway.model.GatewayError
import io.grpc.Status
import org.springframework.graphql.execution.ErrorType

fun Status.toGatewayError(): GatewayError = when (code) {
    Status.Code.INVALID_ARGUMENT ->
        GatewayError(ErrorType.BAD_REQUEST, "INVALID_INPUT", description ?: "invalid input")

    Status.Code.NOT_FOUND ->
        GatewayError(ErrorType.NOT_FOUND, "NOT_FOUND", description ?: "not found")

    Status.Code.FAILED_PRECONDITION ->
        GatewayError(ErrorType.BAD_REQUEST, "FAILED_PRECONDITION", description ?: "operation not allowed")

    Status.Code.ALREADY_EXISTS ->
        GatewayError(ErrorType.BAD_REQUEST, "ALREADY_EXISTS", description ?: "already exists")

    Status.Code.UNAVAILABLE, Status.Code.DEADLINE_EXCEEDED ->
        GatewayError(ErrorType.INTERNAL_ERROR, "SERVICE_UNAVAILABLE", "service temporarily unavailable")

    else ->
        GatewayError(ErrorType.INTERNAL_ERROR, "INTERNAL", "internal error")
}