package com.moviecatalogue.api_gateway.model

import org.springframework.graphql.execution.ErrorType

data class GatewayError(
    val type: ErrorType,
    val code: String,
    val message: String,
)