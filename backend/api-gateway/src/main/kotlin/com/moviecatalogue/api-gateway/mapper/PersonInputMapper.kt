package com.moviecatalogue.api_gateway.mapper

import com.moviecatalogue.api_gateway.model.PersonInputDto
import com.moviecatalogue.catalogue.v1.CreatePersonRequest
import com.moviecatalogue.catalogue.v1.UpdatePersonRequest

fun PersonInputDto.toCreateRequest(): CreatePersonRequest {
    val builder = CreatePersonRequest.newBuilder().setName(name)

    birthDate?.let { builder.setBirthDate(it) }
    description?.let { builder.setDescription(it) }

    return builder.build()
}

fun PersonInputDto.toUpdateRequest(id: String): UpdatePersonRequest {
    val builder = UpdatePersonRequest.newBuilder()
        .setId(id)
        .setName(name)

    birthDate?.let { builder.setBirthDate(it) }
    description?.let { builder.setDescription(it) }

    return builder.build()
}