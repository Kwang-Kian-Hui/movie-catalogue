package com.moviecatalogue.api_gateway.mapper

import com.moviecatalogue.api_gateway.fakes.TestData
import com.moviecatalogue.api_gateway.model.MovieCreditRole
import com.moviecatalogue.catalogue.v1.MovieCreditRole as MovieCreditRoleProto
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class PersonMapperTest {
    @Test
    fun `should map optional person fields when present`() {
        val dto = TestData.person("p1", "Amy Adams", birthDate = "1974-08-20", description = "Actress").toDto()

        assertEquals("1974-08-20", dto.birthDate)
        assertEquals("Actress", dto.description)
    }

    @Test
    fun `should map absent optional person fields to null`() {
        val dto = TestData.person("p1", "Amy Adams").toDto()

        assertNull(dto.birthDate)
        assertNull(dto.description)
    }

    @Test
    fun `should map a credit without a character name`() {
        val credit = TestData.credit(
            "c1", "m1", "p2", MovieCreditRoleProto.MOVIE_CREDIT_ROLE_DIRECTOR,
            person = TestData.person("p2", "Denis Villeneuve"),
        )

        val dto = credit.toMovieCreditDto()

        assertEquals(MovieCreditRole.DIRECTOR, dto.role)
        assertNull(dto.characterName)
        assertEquals("Denis Villeneuve", dto.person.name)
    }

    @Test
    fun `should round trip every role`() {
        MovieCreditRole.entries.forEach { role ->
            assertEquals(role, role.toProto().toModel())
        }
    }

    @Test
    fun `should fail loudly on an unspecified role`() {
        assertFailsWith<IllegalStateException> {
            MovieCreditRoleProto.MOVIE_CREDIT_ROLE_UNSPECIFIED.toModel()
        }
    }
}