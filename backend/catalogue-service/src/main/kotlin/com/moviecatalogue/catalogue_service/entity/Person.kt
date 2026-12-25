package com.moviecatalogue.catalogue_service.entity

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.time.LocalDate

@Entity
@Table(name = "person")
class Person(
    @Column(name = "name", nullable = false)
    var name: String,

    @Column(name = "description")
    var description: String? = null,

    @Column(name = "birth_date")
    var birthDate: LocalDate? = null,
) : AuditedEntity()