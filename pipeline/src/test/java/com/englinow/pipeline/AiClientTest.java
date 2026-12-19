package com.englinow.pipeline;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

class AiClientTest {

    private final RestClient.Builder builder = RestClient.builder();
    private final MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
    private final AiClient client = new AiClient(builder, "http://ai");

    @Test
    void returnsTheThreeLevels() {
        server.expect(requestTo("http://ai/v1/rewrite"))
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(content().json("{\"title\":\"T\",\"facts\":[\"f\"]}"))
                .andRespond(withSuccess("{\"levels\":{\"A2\":\"a\",\"B1\":\"b\",\"B2\":\"c\"}}", MediaType.APPLICATION_JSON));

        assertThat(client.rewrite("T", List.of("f"))).isEqualTo(new AiClient.Levels("a", "b", "c"));
    }

    @Test
    void failsWhenTheServiceFails() {
        server.expect(requestTo("http://ai/v1/rewrite")).andRespond(withServerError());

        assertThatThrownBy(() -> client.rewrite("T", List.of("f"))).isInstanceOf(RestClientException.class);
    }
}
