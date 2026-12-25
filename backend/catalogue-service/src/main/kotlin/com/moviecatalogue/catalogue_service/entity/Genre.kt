package com.moviecatalogue.catalogue_service.entity

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table

@Entity
@Table(name = "genre")
class Genre(
    @Column(name = "name", nullable = false, updatable = false)
    val name: String,
) : AuditedEntity() {
    override fun equals(other: Any?) = other is Genre && name == other.name
    override fun hashCode() = name.hashCode()
}