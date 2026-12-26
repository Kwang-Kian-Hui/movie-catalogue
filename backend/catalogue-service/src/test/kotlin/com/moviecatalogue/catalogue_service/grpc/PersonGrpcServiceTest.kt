package com.moviecatalogue.catalogue_service

import com.moviecatalogue.catalogue.v1.CreatePersonRequest
import com.moviecatalogue.catalogue.v1.CreatePersonResponse
import com.moviecatalogue.catalogue.v1.DeletePersonRequest
import com.moviecatalogue.catalogue.v1.DeletePersonResponse
import com.moviecatalogue.catalogue.v1.GetPersonRequest
import com.moviecatalogue.catalogue.v1.GetPersonResponse
import com.moviecatalogue.catalogue.v1.ListPeopleRequest
import com.moviecatalogue.catalogue.v1.ListPeopleResponse
import com.moviecatalogue.catalogue.v1.MovieCreditRole as MovieCreditRoleProto
import com.moviecatalogue.catalogue.v1.PageRequest
import com.moviecatalogue.catalogue.v1.UpdatePersonRequest
import com.moviecatalogue.catalogue.v1.UpdatePersonResponse
import com.moviecatalogue.catalogue_service.entity.Movie
import com.moviecatalogue.catalogue_service.entity.MovieCredit
import com.moviecatalogue.catalogue_service.entity.MovieCreditRole
import com.moviecatalogue.catalogue_service.entity.MovieStatus
import com.moviecatalogue.catalogue_service.fakes.RecordingObserver
import com.moviecatalogue.catalogue_service.grpc.PersonGrpcService
import com.moviecatalogue.catalogue_service.repository.MovieCreditRepository
import com.moviecatalogue.catalogue_service.repository.MovieRepository
import com.moviecatalogue.catalogue_service.repository.PersonRepository
import io.grpc.Status
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PersonGrpcServiceTest(
    @Autowired private val grpcService: PersonGrpcService,
    @Autowired private val personRepository: PersonRepository,
    @Autowired private val movieRepository: MovieRepository,
    @Autowired private val creditRepository: MovieCreditRepository,
) : PostgresIntegrationTest() {
    private val createdIds = mutableListOf<UUID>()
    private val movieIds = mutableListOf<UUID>()

    @AfterEach
    fun cleanUp() {
        movieRepository.deleteAllById(movieIds)
        personRepository.deleteAllById(createdIds)
        movieIds.clear()
        createdIds.clear()
    }

    private fun create(request: CreatePersonRequest.Builder): RecordingObserver<CreatePersonResponse> {
        val observer = RecordingObserver<CreatePersonResponse>()
        grpcService.createPerson(request.build(), observer)
        observer.values.firstOrNull()?.let { createdIds += UUID.fromString(it.person.id) }
        return observer
    }

    private fun codeOf(observer: RecordingObserver<*>) = Status.fromThrowable(observer.error).code

    @Test
    fun `should create a person and return it`() {
        val observer = create(
            CreatePersonRequest.newBuilder()
                .setName("Christopher Nolan")
                .setBirthDate("1970-07-30")
                .setDescription("Director"),
        )

        val person = observer.values.single().person
        assertTrue(observer.completed)
        assertEquals("Christopher Nolan", person.name)
        assertEquals("1970-07-30", person.birthDate)
        assertEquals("Director", person.description)
    }

    @Test
    fun `should leave optional fields unset when they are not provided`() {
        val person = create(CreatePersonRequest.newBuilder().setName("Nolan")).values.single().person

        assertFalse(person.hasBirthDate())
        assertFalse(person.hasDescription())
    }

    @Test
    fun `should reject a person with a blank name`() {
        val observer = create(CreatePersonRequest.newBuilder().setName("  "))

        assertEquals(Status.Code.INVALID_ARGUMENT, codeOf(observer))
    }

    @Test
    fun `should get a person that was created`() {
        val id = create(CreatePersonRequest.newBuilder().setName("Nolan")).values.single().person.id
        val observer = RecordingObserver<GetPersonResponse>()

        grpcService.getPerson(GetPersonRequest.newBuilder().setId(id).build(), observer)

        assertEquals("Nolan", observer.values.single().person.name)
    }

    @Test
    fun `should return NOT_FOUND for a person that does not exist`() {
        val observer = RecordingObserver<GetPersonResponse>()

        grpcService.getPerson(GetPersonRequest.newBuilder().setId(UUID.randomUUID().toString()).build(), observer)

        assertEquals(Status.Code.NOT_FOUND, codeOf(observer))
    }

    @Test
    fun `should list people sorted by name with page info`() {
        listOf("Zed", "alice", "Bob").forEach { create(CreatePersonRequest.newBuilder().setName(it)) }
        val observer = RecordingObserver<ListPeopleResponse>()

        grpcService.listPeople(
            ListPeopleRequest.newBuilder().setPage(PageRequest.newBuilder().setPage(0).setSize(2)).build(),
            observer,
        )

        val response = observer.values.single()
        assertEquals(listOf("alice", "Bob"), response.peopleList.map { it.name })
        assertEquals(3L, response.pageInfo.totalItems)
        assertEquals(2, response.pageInfo.totalPages)
    }

    @Test
    fun `should reject listing with an unspecified role`() {
        val observer = RecordingObserver<ListPeopleResponse>()

        grpcService.listPeople(
            ListPeopleRequest.newBuilder().setRole(MovieCreditRoleProto.MOVIE_CREDIT_ROLE_UNSPECIFIED).build(),
            observer,
        )

        assertEquals(Status.Code.INVALID_ARGUMENT, codeOf(observer))
    }

    @Test
    fun `should update a person and return the new values`() {
        val id =
            create(CreatePersonRequest.newBuilder().setName("Nolan").setDescription("Old")).values.single().person.id
        val observer = RecordingObserver<UpdatePersonResponse>()

        grpcService.updatePerson(
            UpdatePersonRequest.newBuilder().setId(id).setName("Christopher Nolan").build(),
            observer,
        )

        val person = observer.values.single().person
        assertEquals("Christopher Nolan", person.name)
        assertFalse(person.hasDescription()) 
    }

    @Test
    fun `should return NOT_FOUND when updating a person that does not exist`() {
        val observer = RecordingObserver<UpdatePersonResponse>()

        grpcService.updatePerson(
            UpdatePersonRequest.newBuilder().setId(UUID.randomUUID().toString()).setName("Anyone").build(),
            observer,
        )

        assertEquals(Status.Code.NOT_FOUND, codeOf(observer))
    }

    @Test
    fun `should delete a person`() {
        val id = create(CreatePersonRequest.newBuilder().setName("Nolan")).values.single().person.id
        val deleted = RecordingObserver<DeletePersonResponse>()

        grpcService.deletePerson(DeletePersonRequest.newBuilder().setId(id).build(), deleted)

        assertTrue(deleted.completed)
        val lookup = RecordingObserver<GetPersonResponse>()
        grpcService.getPerson(GetPersonRequest.newBuilder().setId(id).build(), lookup)
        assertEquals(Status.Code.NOT_FOUND, codeOf(lookup))
    }

    @Test
    fun `should return FAILED_PRECONDITION when deleting a person who has credits`() {
        val id = create(CreatePersonRequest.newBuilder().setName("Nolan")).values.single().person.id
        val movie = movieRepository.save(Movie(title = "Test Movie", status = MovieStatus.ENDED, duration = 100))
        movieIds += requireNotNull(movie.id)
        creditRepository.saveAndFlush(
            MovieCredit(movie, personRepository.findById(UUID.fromString(id)).get(), MovieCreditRole.DIRECTOR),
        )
        val observer = RecordingObserver<DeletePersonResponse>()

        grpcService.deletePerson(DeletePersonRequest.newBuilder().setId(id).build(), observer)

        assertEquals(Status.Code.FAILED_PRECONDITION, codeOf(observer))
    }
}