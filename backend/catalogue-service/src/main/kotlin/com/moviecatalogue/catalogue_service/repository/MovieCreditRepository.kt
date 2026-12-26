package com.moviecatalogue.catalogue_service.repository

import com.moviecatalogue.catalogue_service.entity.MovieCredit
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface MovieCreditRepository : JpaRepository<MovieCredit, UUID> {
    fun existsByPersonId(personId: UUID): Boolean
}