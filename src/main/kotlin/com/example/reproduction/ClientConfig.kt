package com.example.reproduction

import org.springframework.boot.ssl.SslBundle
import org.springframework.boot.ssl.SslBundles
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.http.client.JdkClientHttpRequestFactory
import org.springframework.web.client.RestClient
import org.springframework.web.client.support.RestClientAdapter
import org.springframework.web.service.invoker.HttpServiceProxyFactory
import java.net.http.HttpClient

/**
 * Wires a [RestClient] to the Azure Key Vault SSL bundle for mTLS and exposes
 * the [SomeApiClient] `@HttpExchange` interface backed by that client.
 */
@Configuration
class ClientConfig {

    @Bean
    fun someApiClient(sslBundles: SslBundles): SomeApiClient {
        val sslBundle: SslBundle = sslBundles.getBundle("client-bundle")
        val sslContext = sslBundle.createSslContext()

        val httpClient = HttpClient.newBuilder()
            .sslContext(sslContext)
            .build()

        val restClient = RestClient.builder()
            .baseUrl("https://api.example.com")
            .requestFactory(JdkClientHttpRequestFactory(httpClient))
            .build()

        val factory = HttpServiceProxyFactory
            .builderFor(RestClientAdapter.create(restClient))
            .build()

        return factory.createClient(SomeApiClient::class.java)
    }
}
