package com.englinow.pipeline;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.Normalizer;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

/** Grava o contrato do site: content/index.json + content/news/{slug}.json. */
@Component
public class ContentExporter {

    public record Source(String name, String url) {}

    public record Level(String text) {}

    public record News(String slug, String title, Instant publishedAt, Instant updatedAt,
                       List<Source> sources, Map<String, Level> levels) {}

    public record IndexEntry(String slug, String title, Instant publishedAt) {}

    public record Index(Instant generatedAt, List<IndexEntry> news) {}

    private final JsonMapper json;
    private final Path dir;

    public ContentExporter(JsonMapper json, @Value("${englinow.content-dir}") Path dir) {
        this.json = json;
        this.dir = dir;
    }

    public void export(List<News> news) throws IOException {
        Files.createDirectories(dir.resolve("news"));
        for (News n : news) {
            json.writeValue(dir.resolve("news/" + n.slug() + ".json").toFile(), n);
        }
        var entries = news.stream().map(n -> new IndexEntry(n.slug(), n.title(), n.publishedAt())).toList();
        json.writeValue(dir.resolve("index.json").toFile(), new Index(Instant.now(), entries));
    }

    /** AAAA-MM-DD-titulo-em-kebab, sem acento. */
    public static String slug(Instant publishedAt, String title) {
        String ascii = Normalizer.normalize(title, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        String kebab = ascii.toLowerCase().replaceAll("[^a-z0-9]+", "-").replaceAll("(^-|-$)", "");
        return publishedAt.atZone(ZoneOffset.UTC).toLocalDate() + "-" + kebab;
    }
}
