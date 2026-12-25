package com.moviecatalogue.catalogue_service

import com.moviecatalogue.catalogue.v1.ListGenresRequest
import com.moviecatalogue.catalogue.v1.ListGenresResponse
import com.moviecatalogue.catalogue_service.fakes.RecordingObserver
import com.moviecatalogue.catalogue_service.grpc.MovieGrpcService
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class MovieGrpcServiceTest(
    @Autowired private val grpcService: MovieGrpcService,
) : PostgresIntegrationTest() {

    @Test
    fun `should list the seeded genres sorted by name`() {
        val observer = RecordingObserver<ListGenresResponse>()

        grpcService.listGenres(ListGenresRequest.getDefaultInstance(), observer)

        val names = observer.values.single().genresList.map { it.name }
        assertTrue(observer.completed)
        assertTrue("Drama" in names)
        assertEquals(names.sorted(), names)
    }
}