package com.moviecatalogue.api_gateway.config

import com.moviecatalogue.catalogue.v1.MovieCreditServiceGrpc
import com.moviecatalogue.catalogue.v1.MovieServiceGrpc
import com.moviecatalogue.catalogue.v1.PersonServiceGrpc
import com.moviecatalogue.catalogue.v1.SearchServiceGrpc
import com.moviecatalogue.media.v1.MediaServiceGrpc
import io.grpc.ManagedChannel
import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.grpc.client.GrpcChannelFactory

@Configuration
class GrpcClientConfig {
    @Bean
    fun catalogueChannel(
        channels: GrpcChannelFactory,
        @Value("\${moviecatalogue.grpc.catalogue-address}") address: String,
    ): ManagedChannel = channels.createChannel(address)

    @Bean
    fun mediaChannel(
        channels: GrpcChannelFactory,
        @Value("\${moviecatalogue.grpc.media-address}") address: String,
    ): ManagedChannel = channels.createChannel(address)

    @Bean
    fun movieStub(@Qualifier("catalogueChannel") channel: ManagedChannel) =
        MovieServiceGrpc.newBlockingStub(channel)

    @Bean
    fun personStub(@Qualifier("catalogueChannel") channel: ManagedChannel) =
        PersonServiceGrpc.newBlockingStub(channel)

    @Bean
    fun movieCreditStub(@Qualifier("catalogueChannel") channel: ManagedChannel) =
        MovieCreditServiceGrpc.newBlockingStub(channel)

    @Bean
    fun searchStub(@Qualifier("catalogueChannel") channel: ManagedChannel) =
        SearchServiceGrpc.newBlockingStub(channel)

    @Bean
    fun mediaStub(@Qualifier("mediaChannel") channel: ManagedChannel) =
        MediaServiceGrpc.newBlockingStub(channel)
}