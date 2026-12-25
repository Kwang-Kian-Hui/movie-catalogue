package com.moviecatalogue.catalogue_service.service

import com.moviecatalogue.catalogue_service.entity.Genre
import com.moviecatalogue.catalogue_service.repository.GenreRepository
import org.springframework.data.domain.Sort
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class GenreService(
    private val genreRepository: GenreRepository,
) {
    @Transactional(readOnly = true)
    fun listGenres(): List<Genre> = genreRepository.findAll(Sort.by("name"))
}