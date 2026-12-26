package com.moviecatalogue.api_gateway.controller

import com.moviecatalogue.api_gateway.mapper.toDto
import com.moviecatalogue.api_gateway.model.SearchResultDto
import com.moviecatalogue.catalogue.v1.SearchRequest
import com.moviecatalogue.catalogue.v1.SearchServiceGrpc
import org.springframework.graphql.data.method.annotation.Argument
import org.springframework.graphql.data.method.annotation.QueryMapping
import org.springframework.stereotype.Controller

@Controller
class SearchController(
    private val searchStub: SearchServiceGrpc.SearchServiceBlockingStub,
) {
    @QueryMapping
    fun search(@Argument query: String, @Argument limit: Int?): SearchResultDto =
        searchStub.search(
            SearchRequest.newBuilder()
                .setQuery(query)
                .setLimit(limit ?: 0)
                .build(),
        ).toDto()
}