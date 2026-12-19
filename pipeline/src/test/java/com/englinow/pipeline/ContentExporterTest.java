package com.englinow.pipeline;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

class ContentExporterTest {

    private final JsonMapper json = JsonMapper.builder().build();

    @Test
    void everyIndexedSlugHasItsFile(@TempDir Path dir) throws Exception {
        var t = Instant.parse("2026-12-12T09:00:00Z");
        var levels = Map.of("A2", new ContentExporter.Level("a"), "B1", new ContentExporter.Level("b"),
                "B2", new ContentExporter.Level("c"));
        var news = List.of(
                new ContentExporter.News("s-1", "One", t, t, List.of(), levels),
                new ContentExporter.News("s-2", "Two", t, t, List.of(), levels));

        new ContentExporter(json, dir).export(news);

        JsonNode index = json.readTree(dir.resolve("index.json").toFile());
        assertThat(index.get("news")).hasSize(2);
        for (JsonNode entry : index.get("news")) {
            JsonNode n = json.readTree(dir.resolve("news/" + entry.get("slug").asString() + ".json").toFile());
            assertThat(n.get("levels").get("B1").get("text").asString()).isEqualTo("b");
            assertThat(n.get("publishedAt").asString()).isEqualTo("2026-12-12T09:00:00Z");
        }
    }

    @Test
    void slugIsDatePlusKebabTitleWithoutAccents() {
        assertThat(ContentExporter.slug(Instant.parse("2026-12-12T23:30:00Z"), "Explosão na Sérvia: 11 mortos!"))
                .isEqualTo("2026-12-12-explosao-na-servia-11-mortos");
    }
}
