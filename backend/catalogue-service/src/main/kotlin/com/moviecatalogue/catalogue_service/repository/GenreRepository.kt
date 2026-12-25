package com.moviecatalogue.catalogue_service.repository

import com.moviecatalogue.catalogue_service.entity.Genre
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface GenreRepository : JpaRepository<Genre, UUID>