package com.englinow.pipeline;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.networknt.schema.Schema;
import com.networknt.schema.SchemaRegistry;
import com.networknt.schema.SpecificationVersion;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.Normalizer;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

/** Grava o contrato do site (/contract): content/index.json + content/news/{slug}.json. */
@Component
public class ContentExporter {

    public static final int SCHEMA_VERSION = 1;

    public record Source(String name, String url) {}

    /** ADR 0003. kind: event | illustrative. */
    public record Image(String url, String alt, String author, String source, String license,
                        String licenseUrl, String pageUrl, String kind) {}

    public record Word(String term, String definition, String translation) {}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record Level(List<String> paragraphs, String audio, List<Word> vocabulary) {}

    /** category: world | brazil | politics | curiosities | accidents. levels: A2, B1, B2. */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record News(String slug, String title, String summary, String category, boolean sensitive,
                       Instant publishedAt, Instant updatedAt, List<Source> sources, Image image,
                       Map<String, Level> levels) {}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record IndexEntry(String slug, String title, String summary, String category, Instant publishedAt,
                             Image image) {}

    private final JsonMapper json;
    private final Path dir;
    private final Schema newsSchema = schema("news");
    private final Schema indexSchema = schema("index");

    public ContentExporter(JsonMapper json, @Value("${englinow.content-dir}") Path dir) {
        this.json = json;
        this.dir = dir;
    }

    /** Valida tudo antes de gravar: um arquivo inválido não deixa nenhum arquivo desta execução no disco. */
    public void export(List<News> news) throws IOException {
        Map<String, JsonNode> files = new LinkedHashMap<>();
        for (News n : news) {
            files.put("news/" + n.slug() + ".json", validated(newsSchema, n));
        }
        var entries = news.stream().sorted(Comparator.comparing(News::publishedAt).reversed())
                .map(n -> new IndexEntry(n.slug(), n.title(), n.summary(), n.category(), n.publishedAt(), n.image()))
                .toList();
        files.put("index.json", validated(indexSchema, Map.of("generatedAt", Instant.now(), "news", entries)));

        Files.createDirectories(dir.resolve("news"));
        for (var f : files.entrySet()) {
            json.writeValue(dir.resolve(f.getKey()).toFile(), f.getValue());
        }
    }

    private JsonNode validated(Schema schema, Object value) {
        ObjectNode node = json.createObjectNode().put("schemaVersion", SCHEMA_VERSION);
        node.setAll((ObjectNode) json.valueToTree(value));
        var errors = schema.validate(node);
        if (!errors.isEmpty()) {
            throw new IllegalStateException("Conteúdo fora do contrato: " + errors);
        }
        return node;
    }

    static Schema schema(String name) {
        try (var in = ContentExporter.class.getResourceAsStream("/contract/" + name + ".schema.json")) {
            return SchemaRegistry.withDefaultDialect(SpecificationVersion.DRAFT_2020_12).getSchema(in);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    /** AAAA-MM-DD-titulo-em-kebab, sem acento. */
    public static String slug(Instant publishedAt, String title) {
        String ascii = Normalizer.normalize(title, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        String kebab = ascii.toLowerCase().replaceAll("[^a-z0-9]+", "-").replaceAll("(^-|-$)", "");
        return publishedAt.atZone(ZoneOffset.UTC).toLocalDate() + "-" + kebab;
    }
}
