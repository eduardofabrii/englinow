package com.englinow.pipeline;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

/** Os exemplos de /contract/examples conferem com os schemas que o export usa. */
class ContractTest {

    private final JsonMapper json = JsonMapper.builder().build();

    private ObjectNode example(String name) {
        return (ObjectNode) json.readTree(Path.of("../contract/examples/" + name + ".json").toFile());
    }

    @Test
    void examplesMatchSchemas() {
        assertThat(ContentExporter.schema("news").validate(example("news"))).isEmpty();
        assertThat(ContentExporter.schema("index").validate(example("index"))).isEmpty();
    }

    @Test
    void newsWithoutB2Fails() {
        var news = example("news");
        ((ObjectNode) news.get("levels")).remove("B2");
        assertThat(ContentExporter.schema("news").validate(news)).isNotEmpty();
    }

    @Test
    void imageWithoutLicenseFails() {
        var news = example("news");
        ((ObjectNode) news.get("image")).remove("license");
        assertThat(ContentExporter.schema("news").validate(news)).isNotEmpty();
    }
}
