package com.moviecatalogue.api_gateway.fakes

import com.moviecatalogue.catalogue.v1.MovieCreditServiceGrpc
import com.moviecatalogue.catalogue.v1.MovieServiceGrpc
import com.moviecatalogue.catalogue.v1.PersonServiceGrpc
import com.moviecatalogue.catalogue.v1.SearchServiceGrpc
import com.moviecatalogue.media.v1.MediaServiceGrpc
import io.grpc.ManagedChannel
import io.grpc.Server
import io.grpc.inprocess.InProcessChannelBuilder
import io.grpc.inprocess.InProcessServerBuilder
import org.springframework.boot.test.context.TestConfiguration
import org.springframework.context.annotation.Bean

@TestConfiguration
class FakeGrpcConfig {
    private val serverName = InProcessServerBuilder.generateName()

    @Bean
    fun fakeMovieService() = FakeMovieService()

    @Bean
    fun fakePersonService() = FakePersonService()

    @Bean
    fun fakeMovieCreditService() = FakeMovieCreditService()

    @Bean
    fun fakeSearchService() = FakeSearchService()
    
    @Bean
    fun fakeMediaService() = FakeMediaService()

    @Bean(destroyMethod = "shutdownNow")
    fun fakeGrpcServer(
        movieService: FakeMovieService,
        personService: FakePersonService,
        creditService: FakeMovieCreditService,
        searchService: FakeSearchService,
        mediaService: FakeMediaService,
    ): Server =
        InProcessServerBuilder.forName(serverName)
            .directExecutor()
            .addService(movieService)
            .addService(personService)
            .addService(creditService)
            .addService(searchService)
            .addService(mediaService)
            .build()
            .start()

    @Bean(destroyMethod = "shutdownNow")
    fun fakeChannel(server: Server): ManagedChannel =
        InProcessChannelBuilder.forName(serverName).directExecutor().build()

    @Bean
    fun movieStub(channel: ManagedChannel) = MovieServiceGrpc.newBlockingStub(channel)

    @Bean
    fun personStub(channel: ManagedChannel) = PersonServiceGrpc.newBlockingStub(channel)

    @Bean
    fun movieCreditStub(channel: ManagedChannel) = MovieCreditServiceGrpc.newBlockingStub(channel)

    @Bean
    fun searchStub(channel: ManagedChannel) = SearchServiceGrpc.newBlockingStub(channel)
    
    @Bean
    fun mediaStub(channel: ManagedChannel) = MediaServiceGrpc.newBlockingStub(channel)
}