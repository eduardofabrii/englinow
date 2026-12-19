package com.englinow.pipeline;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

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

    private static ContentExporter.Level level(String text) {
        return new ContentExporter.Level(List.of(text), null,
                List.of(new ContentExporter.Word("word", "a definition", "palavra")));
    }

    private static final Map<String, ContentExporter.Level> LEVELS =
            Map.of("A2", level("a"), "B1", level("b"), "B2", level("c"));

    private static ContentExporter.News news(String slug, Instant t, Map<String, ContentExporter.Level> levels) {
        return new ContentExporter.News(slug, "Title", "Summary.", "world", false, t, t,
                List.of(new ContentExporter.Source("Example", "https://example.org")), null, levels);
    }

    @Test
    void indexIsNewestFirstAndEverySlugHasItsFile(@TempDir Path dir) throws Exception {
        var older = Instant.parse("2026-12-11T09:00:00Z");
        var newer = Instant.parse("2026-12-12T09:00:00Z");

        new ContentExporter(json, dir).export(List.of(news("2026-12-11-one", older, LEVELS), news("2026-12-12-two", newer, LEVELS)));

        JsonNode index = json.readTree(dir.resolve("index.json").toFile());
        assertThat(index.get("news").get(0).get("slug").asString()).isEqualTo("2026-12-12-two");
        for (JsonNode entry : index.get("news")) {
            JsonNode n = json.readTree(dir.resolve("news/" + entry.get("slug").asString() + ".json").toFile());
            assertThat(n.get("schemaVersion").asInt()).isEqualTo(1);
            assertThat(n.get("levels").get("B1").get("paragraphs").get(0).asString()).isEqualTo("b");
            assertThat(n.has("image")).isFalse();
            assertThat(n.get("levels").get("B1").has("audio")).isFalse();
        }
        assertThat(index.get("news").get(1).get("publishedAt").asString()).isEqualTo("2026-12-11T09:00:00Z");
    }

    @Test
    void invalidNewsWritesNothing(@TempDir Path dir) {
        var t = Instant.parse("2026-12-12T09:00:00Z");
        var withoutB2 = Map.of("A2", level("a"), "B1", level("b"));

        assertThatThrownBy(() -> new ContentExporter(json, dir)
                .export(List.of(news("2026-12-12-ok", t, LEVELS), news("2026-12-12-bad", t, withoutB2))))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("B2");
        assertThat(Files.exists(dir.resolve("index.json"))).isFalse();
        assertThat(Files.exists(dir.resolve("news"))).isFalse();
    }

    @Test
    void slugIsDatePlusKebabTitleWithoutAccents() {
        assertThat(ContentExporter.slug(Instant.parse("2026-12-12T23:30:00Z"), "Explosão na Sérvia: 11 mortos!"))
                .isEqualTo("2026-12-12-explosao-na-servia-11-mortos");
    }
}
