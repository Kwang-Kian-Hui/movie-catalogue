package com.moviecatalogue.api_gateway.fakes

import com.moviecatalogue.catalogue.v1.MovieServiceGrpc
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
    fun fakeMediaService() = FakeMediaService()

    @Bean(destroyMethod = "shutdownNow")
    fun fakeGrpcServer(movieService: FakeMovieService, mediaService: FakeMediaService): Server =
        InProcessServerBuilder.forName(serverName)
            .directExecutor()
            .addService(movieService)
            .addService(mediaService)
            .build()
            .start()

    @Bean(destroyMethod = "shutdownNow")
    fun fakeChannel(server: Server): ManagedChannel =
        InProcessChannelBuilder.forName(serverName).directExecutor().build()

    @Bean
    fun movieStub(channel: ManagedChannel) = MovieServiceGrpc.newBlockingStub(channel)

    @Bean
    fun mediaStub(channel: ManagedChannel) = MediaServiceGrpc.newBlockingStub(channel)
}