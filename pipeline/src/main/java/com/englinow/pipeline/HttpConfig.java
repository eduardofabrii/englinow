package com.englinow.pipeline;

import java.net.http.HttpClient;
import java.time.Duration;
import org.springframework.boot.restclient.RestClientCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;

@Configuration
class HttpConfig {

    /**
     * No http:// o JDK tenta upgrade h2c e o uvicorn descarta o corpo (422 "body missing"): força HTTP/1.1.
     * Timeout de 60 s por pedido ao ai-service (uma extração de fatos com novas tentativas leva uns 10 s).
     */
    @Bean
    RestClientCustomizer http11() {
        var jdk = HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1).connectTimeout(Duration.ofSeconds(10)).build();
        var factory = new JdkClientHttpRequestFactory(jdk);
        factory.setReadTimeout(Duration.ofSeconds(60));
        return builder -> builder.requestFactory(factory);
    }
}
