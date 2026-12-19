package com.englinow.pipeline;

import java.net.http.HttpClient;
import org.springframework.boot.restclient.RestClientCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;

@Configuration
class HttpConfig {

    /** No http:// o JDK tenta upgrade h2c e o uvicorn descarta o corpo (422 "body missing"): força HTTP/1.1. */
    @Bean
    RestClientCustomizer http11() {
        var jdk = HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1).build();
        return builder -> builder.requestFactory(new JdkClientHttpRequestFactory(jdk));
    }
}
