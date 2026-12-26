package com.moviecatalogue.api_gateway.error

import graphql.GraphQLError
import graphql.GraphqlErrorBuilder
import graphql.schema.DataFetchingEnvironment
import io.grpc.StatusRuntimeException
import org.slf4j.LoggerFactory
import org.springframework.graphql.execution.DataFetcherExceptionResolverAdapter
import org.springframework.graphql.execution.ErrorType
import org.springframework.stereotype.Component

@Component
class GrpcExceptionResolver : DataFetcherExceptionResolverAdapter() {
    private val log = LoggerFactory.getLogger(GrpcExceptionResolver::class.java)

    override fun resolveToSingleError(ex: Throwable, env: DataFetchingEnvironment): GraphQLError? {
        if (ex !is StatusRuntimeException) return null

        val error = ex.status.toGatewayError()
        if (error.type == ErrorType.INTERNAL_ERROR) {
            log.error("gRPC call failed with status {}", ex.status, ex)
        }

        return GraphqlErrorBuilder.newError(env)
            .errorType(error.type)
            .message(error.message)
            .extensions(mapOf("code" to error.code))
            .build()
    }
}