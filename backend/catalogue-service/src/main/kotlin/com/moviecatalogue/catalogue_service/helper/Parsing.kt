package com.moviecatalogue.catalogue_service.helper

import com.moviecatalogue.catalogue_service.exception.InvalidInputException
import java.time.LocalDate
import java.time.format.DateTimeParseException
import java.util.UUID

object Parsing {
    fun parseUuid(value: String, field: String): UUID =
        try {
            UUID.fromString(value)
        } catch (e: IllegalArgumentException) {
            throw InvalidInputException("$field is not a valid id: $value")
        }

    fun parseIsoDate(value: String, field: String): LocalDate =
        try {
            LocalDate.parse(value)
        } catch (e: DateTimeParseException) {
            throw InvalidInputException("$field must be in yyyy-MM-dd format")
        }
}