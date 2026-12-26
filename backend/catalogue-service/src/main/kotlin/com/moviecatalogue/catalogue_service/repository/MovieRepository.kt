package com.moviecatalogue.catalogue_service.repository

import com.moviecatalogue.catalogue_service.entity.Movie
import org.springframework.data.jpa.repository.EntityGraph
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface MovieRepository : JpaRepository<Movie, UUID> {
    @EntityGraph(attributePaths = ["genres"])
    fun findWithGenresById(id: UUID): Movie?
}