package com.englinow.pipeline;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.http.HttpStatus;

class FactStageTest {

    private static Story story(String category, String... sources) {
        return new Story(category, Arrays.stream(sources)
                .map(s -> new SourceItem("t-" + s, "", s, "l", null, s)).toList());
    }

    private static AiClient.Fact fact(String... sources) {
        return new AiClient.Fact("A claim.", List.of(sources));
    }

    private static AiClient.Facts facts(String category, AiClient.Fact... facts) {
        return new AiClient.Facts(List.of(facts), category, false, "m", "extract_facts.v1");
    }

    @Test
    void keepsWithOneConfirmedAndThreeSourcedFacts() {
        var s = story("world", "G1", "Folha", "BBC World");
        assertThat(FactStage.keep(s, facts("world", fact("G1", "Folha"), fact("BBC World"), fact("G1")))).isTrue();
    }

    @Test
    void dropsWithoutAConfirmedFact() {
        var s = story("world", "G1", "Folha");
        assertThat(FactStage.keep(s, facts("world", fact("G1"), fact("Folha"), fact("G1"), fact("Folha")))).isFalse();
    }

    @Test
    void dropsWithFewerThanThreeSourcedFacts() {
        var s = story("world", "G1", "Folha");
        assertThat(FactStage.keep(s, facts("world", fact("G1", "Folha"), fact("G1")))).isFalse();
    }

    @Test
    void outsideSourceDoesNotConfirm() {
        var s = story("world", "G1", "Folha");
        var f = facts("world", fact("G1", "Reuters"), fact("G1"), fact("Folha"), fact("Reuters", "AP"));
        assertThat(FactStage.confirmed(s, f)).isZero();
        assertThat(FactStage.keep(s, f)).isFalse();
    }

    @Test
    void oneSourceCuriosityIsOutsideTheCut() {
        var s = story("curiosities", "G1");
        assertThat(FactStage.keep(s, facts("curiosities", fact("G1"), fact("G1")))).isTrue();
    }

    @Test
    void oneFailingStoryIsSkipped() {
        var ai = mock(AiClient.class);
        var ok = story("world", "G1", "Folha");
        var bad = story("world", "CNN Brasil", "O Globo");
        when(ai.facts(ok)).thenReturn(facts("world", fact("G1", "Folha"), fact("G1"), fact("Folha")));
        when(ai.facts(bad)).thenThrow(new HttpServerErrorException(HttpStatus.BAD_GATEWAY));

        assertThat(new FactStage(ai).run(List.of(bad, ok))).extracting(FactStage.Extracted::story).containsExactly(ok);
    }

    @Test
    void failsWhenEveryStoryFails() {
        var ai = mock(AiClient.class);
        when(ai.facts(any())).thenThrow(new HttpServerErrorException(HttpStatus.BAD_GATEWAY));

        assertThatThrownBy(() -> new FactStage(ai).run(List.of(story("world", "G1", "Folha"), story("brazil", "G1", "Folha"))))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("todas as 2");
    }

    @Test
    void withoutLlmKeyTheStageIsSkipped() {
        var ai = mock(AiClient.class);
        when(ai.facts(any())).thenThrow(new HttpServerErrorException(HttpStatus.SERVICE_UNAVAILABLE));

        assertThat(new FactStage(ai).run(List.of(story("world", "G1", "Folha")))).isEmpty();
    }
}
