package com.moviecatalogue.catalogue_service

import com.moviecatalogue.catalogue.v1.CreateMovieRequest
import com.moviecatalogue.catalogue.v1.CreateMovieResponse
import com.moviecatalogue.catalogue.v1.GetMovieRequest
import com.moviecatalogue.catalogue.v1.GetMovieResponse
import com.moviecatalogue.catalogue.v1.ListGenresRequest
import com.moviecatalogue.catalogue.v1.ListGenresResponse
import com.moviecatalogue.catalogue.v1.ListMoviesRequest
import com.moviecatalogue.catalogue.v1.ListMoviesResponse
import com.moviecatalogue.catalogue.v1.UpdateMovieRequest
import com.moviecatalogue.catalogue.v1.UpdateMovieResponse
import com.moviecatalogue.catalogue.v1.DeleteMovieRequest
import com.moviecatalogue.catalogue.v1.DeleteMovieResponse
import com.moviecatalogue.catalogue.v1.MovieStatus as MovieStatusProto
import com.moviecatalogue.catalogue.v1.MovieSortField as MovieSortFieldProto
import com.moviecatalogue.catalogue.v1.PageRequest
import com.moviecatalogue.catalogue.v1.SortDirection as SortDirectionProto
import com.moviecatalogue.catalogue_service.fakes.RecordingObserver
import com.moviecatalogue.catalogue_service.grpc.MovieGrpcService
import com.moviecatalogue.catalogue_service.repository.GenreRepository
import com.moviecatalogue.catalogue_service.repository.MovieRepository
import io.grpc.Status
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class MovieGrpcServiceTest(
    @Autowired private val grpcService: MovieGrpcService,
    @Autowired private val movieRepository: MovieRepository,
    @Autowired private val genreRepository: GenreRepository,
) : PostgresIntegrationTest() {
    private val createdIds = mutableListOf<UUID>()

    @AfterEach
    fun cleanUp() {
        movieRepository.deleteAllById(createdIds)
        createdIds.clear()
    }

    private fun createRequest(title: String = "Inception") =
        CreateMovieRequest.newBuilder()
            .setTitle(title)
            .setStatus(MovieStatusProto.MOVIE_STATUS_ENDED)
            .setDuration(148)

    private fun create(request: CreateMovieRequest.Builder): RecordingObserver<CreateMovieResponse> {
        val observer = RecordingObserver<CreateMovieResponse>()
        grpcService.createMovie(request.build(), observer)
        observer.values.firstOrNull()?.let { createdIds += UUID.fromString(it.movie.id) }
        return observer
    }

    private fun codeOf(observer: RecordingObserver<*>) = Status.fromThrowable(observer.error).code

    @Test
    fun `should list the seeded genres sorted by name`() {
        val observer = RecordingObserver<ListGenresResponse>()

        grpcService.listGenres(ListGenresRequest.getDefaultInstance(), observer)

        val names = observer.values.single().genresList.map { it.name }
        assertTrue(observer.completed)
        assertTrue("Drama" in names)
        assertEquals(names.sorted(), names)
    }

    @Test
    fun `should create a movie and return it with its genres and timestamps`() {
        val drama = genreRepository.findAll().first { it.name == "Drama" }.id.toString()

        val observer = create(createRequest().setReleaseDate("2010-07-16").addGenreIds(drama))

        val movie = observer.values.single().movie
        assertTrue(observer.completed)
        assertEquals("Inception", movie.title)
        assertEquals(MovieStatusProto.MOVIE_STATUS_ENDED, movie.status)
        assertEquals(148, movie.duration)
        assertEquals("2010-07-16", movie.releaseDate)
        assertEquals(listOf("Drama"), movie.genresList.map { it.name })
        assertTrue(movie.createdAt.seconds > 0)
    }

    @Test
    fun `should leave optional fields unset when they are not provided`() {
        val observer = create(
            CreateMovieRequest.newBuilder().setTitle("Untitled").setStatus(MovieStatusProto.MOVIE_STATUS_COMING_SOON)
        )

        val movie = observer.values.single().movie
        assertFalse(movie.hasDescription())
        assertFalse(movie.hasDuration())
        assertFalse(movie.hasMovieArtId())
        assertFalse(movie.hasReleaseDate())
    }

    @Test
    fun `should reject a movie whose status is unspecified`() {
        val observer = create(CreateMovieRequest.newBuilder().setTitle("Inception"))

        assertEquals(Status.Code.INVALID_ARGUMENT, codeOf(observer))
        assertTrue(observer.values.isEmpty())
    }

    @Test
    fun `should reject a movie with a blank title`() {
        val observer = create(createRequest(title = "  "))

        assertEquals(Status.Code.INVALID_ARGUMENT, codeOf(observer))
    }

    @Test
    fun `should get a movie that was created`() {
        val id = create(createRequest()).values.single().movie.id
        val observer = RecordingObserver<GetMovieResponse>()

        grpcService.getMovie(GetMovieRequest.newBuilder().setId(id).build(), observer)

        assertEquals("Inception", observer.values.single().movie.title)
    }

    @Test
    fun `should return NOT_FOUND for a movie that does not exist`() {
        val observer = RecordingObserver<GetMovieResponse>()

        grpcService.getMovie(GetMovieRequest.newBuilder().setId(UUID.randomUUID().toString()).build(), observer)

        assertEquals(Status.Code.NOT_FOUND, codeOf(observer))
    }

    @Test
    fun `should return INVALID_ARGUMENT for a malformed movie id`() {
        val observer = RecordingObserver<GetMovieResponse>()

        grpcService.getMovie(GetMovieRequest.newBuilder().setId("abc").build(), observer)

        assertEquals(Status.Code.INVALID_ARGUMENT, codeOf(observer))
    }

    @Test
    fun `should list movies with their genres and page info`() {
        val drama = genreRepository.findAll().first { it.name == "Drama" }.id.toString()
        create(createRequest("List Test A").addGenreIds(drama))
        create(createRequest("List Test B").addGenreIds(drama))
        val observer = RecordingObserver<ListMoviesResponse>()

        grpcService.listMovies(
            ListMoviesRequest.newBuilder()
                .setPage(PageRequest.newBuilder().setPage(0).setSize(1))
                .setGenreId(drama)
                .setSortField(MovieSortFieldProto.MOVIE_SORT_FIELD_TITLE)
                .setSortDirection(SortDirectionProto.SORT_DIRECTION_ASC)
                .build(),
            observer,
        )

        val response = observer.values.single()
        assertEquals(listOf("List Test A"), response.moviesList.map { it.title })
        assertEquals(listOf("Drama"), response.getMovies(0).genresList.map { it.name })
        assertEquals(2L, response.pageInfo.totalItems)
        assertEquals(2, response.pageInfo.totalPages)
        assertEquals(1, response.pageInfo.size)
    }

    @Test
    fun `should reject listing with an unspecified status filter`() {
        val observer = RecordingObserver<ListMoviesResponse>()

        grpcService.listMovies(
            ListMoviesRequest.newBuilder().setStatus(MovieStatusProto.MOVIE_STATUS_UNSPECIFIED).build(),
            observer,
        )

        assertEquals(Status.Code.INVALID_ARGUMENT, codeOf(observer))
    }

    @Test
    fun `should update a movie and return the new values`() {
        val id = create(createRequest()).values.single().movie.id
        val observer = RecordingObserver<UpdateMovieResponse>()

        grpcService.updateMovie(
            UpdateMovieRequest.newBuilder()
                .setId(id)
                .setTitle("Interstellar")
                .setStatus(MovieStatusProto.MOVIE_STATUS_AIRING)
                .build(),
            observer,
        )

        val movie = observer.values.single().movie
        assertEquals("Interstellar", movie.title)
        assertEquals(MovieStatusProto.MOVIE_STATUS_AIRING, movie.status)
        assertFalse(movie.hasDuration()) // not resent, so cleared
    }

    @Test
    fun `should return NOT_FOUND when updating a movie that does not exist`() {
        val observer = RecordingObserver<UpdateMovieResponse>()

        grpcService.updateMovie(
            UpdateMovieRequest.newBuilder()
                .setId(UUID.randomUUID().toString())
                .setTitle("Anything")
                .setStatus(MovieStatusProto.MOVIE_STATUS_ENDED)
                .build(),
            observer,
        )

        assertEquals(Status.Code.NOT_FOUND, codeOf(observer))
    }

    @Test
    fun `should reject an update with an unspecified status`() {
        val id = create(createRequest()).values.single().movie.id
        val observer = RecordingObserver<UpdateMovieResponse>()

        grpcService.updateMovie(
            UpdateMovieRequest.newBuilder().setId(id).setTitle("Anything").build(),
            observer,
        )

        assertEquals(Status.Code.INVALID_ARGUMENT, codeOf(observer))
    }

    @Test
    fun `should delete a movie and return its art id`() {
        val artId = UUID.randomUUID().toString()
        val id = create(createRequest().setMovieArtId(artId)).values.single().movie.id
        val deleted = RecordingObserver<DeleteMovieResponse>()

        grpcService.deleteMovie(DeleteMovieRequest.newBuilder().setId(id).build(), deleted)

        assertEquals(artId, deleted.values.single().movieArtId)
        val lookup = RecordingObserver<GetMovieResponse>()
        grpcService.getMovie(GetMovieRequest.newBuilder().setId(id).build(), lookup)
        assertEquals(Status.Code.NOT_FOUND, codeOf(lookup))
    }

    @Test
    fun `should leave the art id unset when the deleted movie had none`() {
        val id = create(createRequest()).values.single().movie.id
        val observer = RecordingObserver<DeleteMovieResponse>()

        grpcService.deleteMovie(DeleteMovieRequest.newBuilder().setId(id).build(), observer)

        assertFalse(observer.values.single().hasMovieArtId())
    }

    @Test
    fun `should return NOT_FOUND when deleting a movie that does not exist`() {
        val observer = RecordingObserver<DeleteMovieResponse>()

        grpcService.deleteMovie(DeleteMovieRequest.newBuilder().setId(UUID.randomUUID().toString()).build(), observer)

        assertEquals(Status.Code.NOT_FOUND, codeOf(observer))
    }
}