package com.englinow.pipeline;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;
import java.util.stream.IntStream;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/** Cliente do ai-service. Os records seguem o ai-service/openapi.json. */
@Component
public class AiClient {

    public record RewriteRequest(String title, List<String> facts) {}

    public record Levels(@JsonProperty("A2") String a2, @JsonProperty("B1") String b1, @JsonProperty("B2") String b2) {}

    public record RewriteResponse(Levels levels) {}

    public record ClusterItem(int id, String title, String summary) {}

    public record ClusterRequest(List<ClusterItem> items, double sim) {}

    public record Group(List<Integer> ids, String category) {}

    public record ClusterResponse(List<Group> groups) {}

    private final RestClient http;

    public AiClient(RestClient.Builder builder, @Value("${englinow.ai-url}") String baseUrl) {
        this.http = builder.baseUrl(baseUrl).build();
    }

    /** Lança exceção em qualquer resposta que não seja 2xx: o pipeline deve parar. */
    public Levels rewrite(String title, List<String> facts) {
        return http.post().uri("/v1/rewrite").contentType(MediaType.APPLICATION_JSON).body(new RewriteRequest(title, facts))
                .retrieve().body(RewriteResponse.class).levels();
    }

    /** Agrupa os itens em notícias; o id de cada item é a posição dele na lista. */
    public List<Story> cluster(List<SourceItem> items, double sim) {
        var request = new ClusterRequest(IntStream.range(0, items.size())
                .mapToObj(i -> new ClusterItem(i, items.get(i).title(), items.get(i).summary())).toList(), sim);
        var groups = http.post().uri("/v1/cluster").contentType(MediaType.APPLICATION_JSON).body(request)
                .retrieve().body(ClusterResponse.class).groups();
        return groups.stream().map(g -> new Story(g.category(), g.ids().stream().map(items::get).toList())).toList();
    }
}
