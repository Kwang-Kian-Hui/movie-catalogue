package com.moviecatalogue.catalogue_service.repository

import com.moviecatalogue.catalogue_service.entity.Person
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface PersonRepository : JpaRepository<Person, UUID>