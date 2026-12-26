package com.moviecatalogue.catalogue_service

import com.moviecatalogue.catalogue.v1.AddMovieCreditRequest
import com.moviecatalogue.catalogue.v1.AddMovieCreditResponse
import com.moviecatalogue.catalogue.v1.DeleteMovieCreditRequest
import com.moviecatalogue.catalogue.v1.DeleteMovieCreditResponse
import com.moviecatalogue.catalogue.v1.ListMovieCreditsRequest
import com.moviecatalogue.catalogue.v1.ListMovieCreditsResponse
import com.moviecatalogue.catalogue.v1.ListPersonCreditsRequest
import com.moviecatalogue.catalogue.v1.ListPersonCreditsResponse
import com.moviecatalogue.catalogue.v1.MovieCreditRole as MovieCreditRoleProto
import com.moviecatalogue.catalogue.v1.UpdateMovieCreditRequest
import com.moviecatalogue.catalogue.v1.UpdateMovieCreditResponse
import com.moviecatalogue.catalogue_service.entity.Movie
import com.moviecatalogue.catalogue_service.entity.MovieStatus
import com.moviecatalogue.catalogue_service.entity.Person
import com.moviecatalogue.catalogue_service.fakes.RecordingObserver
import com.moviecatalogue.catalogue_service.grpc.MovieCreditGrpcService
import com.moviecatalogue.catalogue_service.repository.GenreRepository
import com.moviecatalogue.catalogue_service.repository.MovieRepository
import com.moviecatalogue.catalogue_service.repository.PersonRepository
import io.grpc.Status
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import java.time.LocalDate
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class MovieCreditGrpcServiceTest(
    @Autowired private val grpcService: MovieCreditGrpcService,
    @Autowired private val movieRepository: MovieRepository,
    @Autowired private val personRepository: PersonRepository,
    @Autowired private val genreRepository: GenreRepository,
) : PostgresIntegrationTest() {
    private val movieIds = mutableListOf<UUID>()
    private val personIds = mutableListOf<UUID>()

    @AfterEach
    fun cleanUp() {
        // Deleting the movies removes their credits (database cascade), which frees the people
        movieRepository.deleteAllById(movieIds)
        personRepository.deleteAllById(personIds)
        movieIds.clear()
        personIds.clear()
    }

    private fun movie(title: String = "Inception", releaseDate: LocalDate? = null, genre: String? = null): Movie {
        val movie = Movie(title = title, status = MovieStatus.ENDED, duration = 100, releaseDate = releaseDate)
        genre?.let { name -> movie.genres.add(genreRepository.findAll().first { it.name == name }) }
        return movieRepository.save(movie).also { movieIds += requireNotNull(it.id) }
    }

    private fun person(name: String = "Leonardo DiCaprio"): Person =
        personRepository.save(Person(name = name)).also { personIds += requireNotNull(it.id) }

    private fun add(
        movie: Movie,
        person: Person,
        role: MovieCreditRoleProto = MovieCreditRoleProto.MOVIE_CREDIT_ROLE_ACTOR,
        character: String? = "Cobb",
    ): RecordingObserver<AddMovieCreditResponse> {
        val request = AddMovieCreditRequest.newBuilder()
            .setMovieId(movie.id.toString())
            .setPersonId(person.id.toString())
            .setRole(role)
        character?.let { request.setCharacterName(it) }
        val observer = RecordingObserver<AddMovieCreditResponse>()
        grpcService.addMovieCredit(request.build(), observer)
        return observer
    }

    private fun update(
        id: String,
        role: MovieCreditRoleProto,
        character: String?
    ): RecordingObserver<UpdateMovieCreditResponse> {
        val request = UpdateMovieCreditRequest.newBuilder().setId(id).setRole(role)
        character?.let { request.setCharacterName(it) }
        val observer = RecordingObserver<UpdateMovieCreditResponse>()
        grpcService.updateMovieCredit(request.build(), observer)
        return observer
    }

    private fun codeOf(observer: RecordingObserver<*>) = Status.fromThrowable(observer.error).code

    @Test
    fun `should add a credit and return it with the movie and person`() {
        val observer = add(movie(genre = "Drama"), person())

        val credit = observer.values.single().credit
        assertTrue(observer.completed)
        assertEquals("Cobb", credit.characterName)
        assertEquals(MovieCreditRoleProto.MOVIE_CREDIT_ROLE_ACTOR, credit.role)
        assertEquals("Leonardo DiCaprio", credit.person.name)
        assertEquals("Inception", credit.movie.title)
        assertEquals(listOf("Drama"), credit.movie.genresList.map { it.name })
    }

    @Test
    fun `should leave the character unset for a director`() {
        val credit =
            add(movie(), person(), MovieCreditRoleProto.MOVIE_CREDIT_ROLE_DIRECTOR, null).values.single().credit

        assertFalse(credit.hasCharacterName())
    }

    @Test
    fun `should return ALREADY_EXISTS for a duplicate credit`() {
        val movie = movie()
        val person = person()
        add(movie, person)

        assertEquals(Status.Code.ALREADY_EXISTS, codeOf(add(movie, person)))
    }

    @Test
    fun `should reject a credit with an unspecified role`() {
        val observer = add(movie(), person(), MovieCreditRoleProto.MOVIE_CREDIT_ROLE_UNSPECIFIED)

        assertEquals(Status.Code.INVALID_ARGUMENT, codeOf(observer))
    }

    @Test
    fun `should return NOT_FOUND when the person does not exist`() {
        val request = AddMovieCreditRequest.newBuilder()
            .setMovieId(movie().id.toString())
            .setPersonId(UUID.randomUUID().toString())
            .setRole(MovieCreditRoleProto.MOVIE_CREDIT_ROLE_ACTOR)
            .build()
        val observer = RecordingObserver<AddMovieCreditResponse>()

        grpcService.addMovieCredit(request, observer)

        assertEquals(Status.Code.NOT_FOUND, codeOf(observer))
    }

    @Test
    fun `should list a person's credits with each movie and its genres`() {
        val person = person()
        add(movie("Older", LocalDate.of(2010, 7, 16), "Drama"), person, character = "A")
        add(movie("Newer", LocalDate.of(2024, 1, 1), "Comedy"), person, character = "B")
        val observer = RecordingObserver<ListPersonCreditsResponse>()

        grpcService.listPersonCredits(
            ListPersonCreditsRequest.newBuilder().setPersonId(person.id.toString()).build(),
            observer
        )

        val credits = observer.values.single().creditsList
        assertEquals(listOf("Newer", "Older"), credits.map { it.movie.title })
        assertEquals(listOf("Comedy"), credits[0].movie.genresList.map { it.name })
    }

    @Test
    fun `should list a movie's credits with each person and filter by role`() {
        val movie = movie()
        add(movie, person("Nolan"), MovieCreditRoleProto.MOVIE_CREDIT_ROLE_DIRECTOR, null)
        add(movie, person("DiCaprio"))
        val all = RecordingObserver<ListMovieCreditsResponse>()
        val directors = RecordingObserver<ListMovieCreditsResponse>()

        grpcService.listMovieCredits(ListMovieCreditsRequest.newBuilder().setMovieId(movie.id.toString()).build(), all)
        grpcService.listMovieCredits(
            ListMovieCreditsRequest.newBuilder()
                .setMovieId(movie.id.toString())
                .setRole(MovieCreditRoleProto.MOVIE_CREDIT_ROLE_DIRECTOR)
                .build(),
            directors,
        )

        assertEquals(2, all.values.single().creditsCount)
        assertEquals(listOf("Nolan"), directors.values.single().creditsList.map { it.person.name })
    }

    @Test
    fun `should return NOT_FOUND when listing credits for an unknown movie`() {
        val observer = RecordingObserver<ListMovieCreditsResponse>()

        grpcService.listMovieCredits(
            ListMovieCreditsRequest.newBuilder().setMovieId(UUID.randomUUID().toString()).build(), observer
        )

        assertEquals(Status.Code.NOT_FOUND, codeOf(observer))
    }

    @Test
    fun `should update a credit and return it with the movie genres and person`() {
        val creditId = add(movie(genre = "Drama"), person("DiCaprio"), character = "Cobb").values.single().credit.id

        val observer = update(creditId, MovieCreditRoleProto.MOVIE_CREDIT_ROLE_ACTOR, "Dom Cobb")

        val credit = observer.values.single().credit
        assertEquals("Dom Cobb", credit.characterName)
        assertEquals("DiCaprio", credit.person.name)
        assertEquals(listOf("Drama"), credit.movie.genresList.map { it.name })
    }

    @Test
    fun `should clear the character when an actor becomes a director`() {
        val creditId = add(movie(), person(), character = "Cobb").values.single().credit.id

        val credit = update(creditId, MovieCreditRoleProto.MOVIE_CREDIT_ROLE_DIRECTOR, null).values.single().credit

        assertEquals(MovieCreditRoleProto.MOVIE_CREDIT_ROLE_DIRECTOR, credit.role)
        assertFalse(credit.hasCharacterName())
    }

    @Test
    fun `should return ALREADY_EXISTS when an update duplicates another credit`() {
        val movie = movie()
        val person = person()
        add(movie, person, character = "Twin A")
        val secondId = add(movie, person, character = "Twin B").values.single().credit.id

        val observer = update(secondId, MovieCreditRoleProto.MOVIE_CREDIT_ROLE_ACTOR, "Twin A")

        assertEquals(Status.Code.ALREADY_EXISTS, codeOf(observer))
    }

    @Test
    fun `should reject an update with an unspecified role`() {
        val creditId = add(movie(), person()).values.single().credit.id

        val observer = update(creditId, MovieCreditRoleProto.MOVIE_CREDIT_ROLE_UNSPECIFIED, null)

        assertEquals(Status.Code.INVALID_ARGUMENT, codeOf(observer))
    }

    @Test
    fun `should return NOT_FOUND when updating a credit that does not exist`() {
        val observer = update(UUID.randomUUID().toString(), MovieCreditRoleProto.MOVIE_CREDIT_ROLE_ACTOR, null)

        assertEquals(Status.Code.NOT_FOUND, codeOf(observer))
    }

    @Test
    fun `should delete a credit`() {
        val movie = movie()
        val creditId = add(movie, person()).values.single().credit.id
        val deleted = RecordingObserver<DeleteMovieCreditResponse>()

        grpcService.deleteMovieCredit(DeleteMovieCreditRequest.newBuilder().setId(creditId).build(), deleted)

        assertTrue(deleted.completed)
        val remaining = RecordingObserver<ListMovieCreditsResponse>()
        grpcService.listMovieCredits(
            ListMovieCreditsRequest.newBuilder().setMovieId(movie.id.toString()).build(),
            remaining
        )
        assertEquals(0, remaining.values.single().creditsCount)
    }

    @Test
    fun `should return NOT_FOUND when deleting a credit that does not exist`() {
        val observer = RecordingObserver<DeleteMovieCreditResponse>()

        grpcService.deleteMovieCredit(
            DeleteMovieCreditRequest.newBuilder().setId(UUID.randomUUID().toString()).build(),
            observer
        )

        assertEquals(Status.Code.NOT_FOUND, codeOf(observer))
    }
}