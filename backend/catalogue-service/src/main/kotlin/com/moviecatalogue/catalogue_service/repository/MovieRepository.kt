package com.moviecatalogue.catalogue_service.repository

import com.moviecatalogue.catalogue_service.entity.Movie
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.EntityGraph
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.JpaSpecificationExecutor
import java.util.UUID

interface MovieRepository : JpaRepository<Movie, UUID>, JpaSpecificationExecutor<Movie> {
    @EntityGraph(attributePaths = ["genres"])
    fun findWithGenresById(id: UUID): Movie?

    fun findByTitleContainingIgnoreCase(title: String, pageable: Pageable): List<Movie>
}