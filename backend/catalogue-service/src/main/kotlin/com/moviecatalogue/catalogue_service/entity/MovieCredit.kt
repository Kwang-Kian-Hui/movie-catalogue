package com.moviecatalogue.catalogue_service.entity

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.FetchType
import jakarta.persistence.JoinColumn
import jakarta.persistence.ManyToOne
import jakarta.persistence.Table

@Entity
@Table(name = "movie_credit")
class MovieCredit(
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "movie_id", nullable = false)
    var movie: Movie,

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "person_id", nullable = false)
    var person: Person,

    @Enumerated(EnumType.STRING)
    @Column(name = "role", nullable = false)
    var role: MovieCreditRole,

    @Column(name = "character_name")
    var characterName: String? = null,
) : AuditedEntity()