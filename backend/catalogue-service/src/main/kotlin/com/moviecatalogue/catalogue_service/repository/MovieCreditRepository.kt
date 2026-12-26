package com.moviecatalogue.catalogue_service.repository

import com.moviecatalogue.catalogue_service.entity.MovieCredit
import com.moviecatalogue.catalogue_service.entity.MovieCreditRole
import org.springframework.data.jpa.repository.EntityGraph
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.util.UUID

interface MovieCreditRepository : JpaRepository<MovieCredit, UUID> {
    fun existsByPersonId(personId: UUID): Boolean
    
    fun existsByMovieIdAndPersonIdAndRoleAndCharacterName(
        movieId: UUID,
        personId: UUID,
        role: MovieCreditRole,
        characterName: String?,
    ): Boolean

    @EntityGraph(attributePaths = ["person", "movie", "movie.genres"])
    fun findWithDetailsById(id: UUID): MovieCredit?
    
    @Query(
        """
        select c from MovieCredit c
        join fetch c.person p
        join fetch c.movie
        where c.movie.id = :movieId
        order by c.role, lower(p.name), c.id
        """,
    )
    fun listForMovie(@Param("movieId") movieId: UUID): List<MovieCredit>

    @Query(
        """
        select c from MovieCredit c
        join fetch c.person p
        join fetch c.movie
        where c.movie.id = :movieId and c.role = :role
        order by lower(p.name), c.id
        """,
    )
    fun listForMovieAndRole(
        @Param("movieId") movieId: UUID,
        @Param("role") role: MovieCreditRole,
    ): List<MovieCredit>

    @Query(
        """
        select c from MovieCredit c
        join fetch c.person
        join fetch c.movie m
        left join fetch m.genres
        where c.person.id = :personId
        order by m.releaseDate desc nulls last, lower(m.title), c.id
        """,
    )
    fun listForPerson(@Param("personId") personId: UUID): List<MovieCredit>
}
