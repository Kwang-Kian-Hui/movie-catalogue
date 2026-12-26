package com.moviecatalogue.api_gateway.mapper

import com.google.protobuf.Timestamp
import com.moviecatalogue.api_gateway.model.MovieStatus
import com.moviecatalogue.catalogue.v1.Movie
import com.moviecatalogue.catalogue.v1.MovieStatus as MovieStatusProto
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class MovieMapperTest {
    private val timestamp = Timestamp.newBuilder().setSeconds(1_700_000_000).setNanos(500_000_000).build()

    @Test
    fun `should map present optional fields`() {
        val dto = Movie.newBuilder()
            .setId("m1")
            .setTitle("Arrival")
            .setDescription("Linguist meets aliens")
            .setDuration(116)
            .setReleaseDate("2016-11-11")
            .setMovieArtId("art-1")
            .setStatus(MovieStatusProto.MOVIE_STATUS_ENDED)
            .setCreatedAt(timestamp)
            .setUpdatedAt(timestamp)
            .build()
            .toDto()

        assertEquals("Linguist meets aliens", dto.description)
        assertEquals(116, dto.duration)
        assertEquals("2016-11-11", dto.releaseDate)
        assertEquals("art-1", dto.movieArtId)
        assertEquals(MovieStatus.ENDED, dto.status)
    }

    @Test
    fun `should map absent optional fields to null`() {
        val dto = Movie.newBuilder()
            .setId("m1")
            .setTitle("Arrival")
            .setStatus(MovieStatusProto.MOVIE_STATUS_AIRING)
            .setCreatedAt(timestamp)
            .setUpdatedAt(timestamp)
            .build()
            .toDto()

        assertNull(dto.description)
        assertNull(dto.duration)
        assertNull(dto.releaseDate)
        assertNull(dto.movieArtId)
    }

    @Test
    fun `should convert timestamps to ISO strings keeping fractions`() {
        val dto = Movie.newBuilder()
            .setId("m1")
            .setTitle("Arrival")
            .setStatus(MovieStatusProto.MOVIE_STATUS_AIRING)
            .setCreatedAt(timestamp)
            .setUpdatedAt(timestamp)
            .build()
            .toDto()

        assertEquals("2023-11-14T22:13:20.500Z", dto.createdAt)
    }

    @Test
    fun `should fail loudly on an unspecified status`() {
        assertFailsWith<IllegalStateException> {
            MovieStatusProto.MOVIE_STATUS_UNSPECIFIED.toModel()
        }
    }

    @Test
    fun `should fail loudly on an unrecognized status`() {
        assertFailsWith<IllegalStateException> {
            MovieStatusProto.UNRECOGNIZED.toModel()
        }
    }
}