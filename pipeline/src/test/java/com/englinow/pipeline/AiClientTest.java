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

    @Test
    void clusterMapsIdsBackToItems() {
        var a = new SourceItem("A", "sa", "G1", "l1", null, "G1");
        var b = new SourceItem("B", "", "BBC World", "l2", null, "BBC World");
        server.expect(requestTo("http://ai/v1/cluster"))
                .andExpect(content().json("{\"items\":[{\"id\":0,\"title\":\"A\",\"summary\":\"sa\"},{\"id\":1,\"title\":\"B\",\"summary\":\"\"}],\"sim\":0.6}"))
                .andRespond(withSuccess("{\"groups\":[{\"ids\":[1,0],\"category\":\"world\"}]}", MediaType.APPLICATION_JSON));

        assertThat(client.cluster(List.of(a, b), 0.6)).containsExactly(new Story("world", List.of(b, a)));
    }

    @Test
    void clusterFailsWhenTheServiceFails() {
        server.expect(requestTo("http://ai/v1/cluster")).andRespond(withServerError());

        assertThatThrownBy(() -> client.cluster(List.of(new SourceItem("A", "", "G1", "l", null, "G1")), 0.6))
                .isInstanceOf(RestClientException.class);
    }

    @Test
    void factsSendsTheItemsAndReadsTheAnswer() {
        var story = new Story("world", List.of(new SourceItem("T", "s", "G1", "l", null, "G1")));
        server.expect(requestTo("http://ai/v1/facts"))
                .andExpect(content().json("{\"items\":[{\"source\":\"G1\",\"title\":\"T\",\"summary\":\"s\"}]}"))
                .andRespond(withSuccess("{\"facts\":[{\"text\":\"x\",\"sources\":[\"G1\"]}],\"category\":\"politics\",\"sensitive\":true,\"model\":\"m\",\"prompt_version\":\"v1\"}", MediaType.APPLICATION_JSON));

        assertThat(client.facts(story)).isEqualTo(new AiClient.Facts(List.of(new AiClient.Fact("x", List.of("G1"))), "politics", true, "m", "v1"));
    }

    @Test
    void factsFailsWhenTheServiceFails() {
        server.expect(requestTo("http://ai/v1/facts")).andRespond(withServerError());

        assertThatThrownBy(() -> client.facts(new Story("world", List.of(new SourceItem("T", "", "G1", "l", null, "G1")))))
                .isInstanceOf(RestClientException.class);
    }
}
