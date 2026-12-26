package com.moviecatalogue.catalogue_service.helper

import com.moviecatalogue.catalogue_service.exception.InvalidInputException

object Paging {
    const val DEFAULT_PAGE_SIZE = 10
    const val MAX_PAGE_SIZE = 100

    fun effectiveSize(page: Int, size: Int): Int {
        if (page < 0) throw InvalidInputException("page must not be negative")
        if (size < 0) throw InvalidInputException("size must not be negative")
        return if (size == 0) DEFAULT_PAGE_SIZE else minOf(size, MAX_PAGE_SIZE)
    }
}