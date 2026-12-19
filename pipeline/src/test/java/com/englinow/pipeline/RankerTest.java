package com.englinow.pipeline;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class RankerTest {

    private static final Map<String, Integer> QUOTA =
            Map.of("world", 3, "brazil", 3, "politics", 2, "accidents", 1, "curiosities", 1);

    private static Ranker ranker(int size) {
        return new Ranker(new RankProperties(
                new RankProperties.Filter(List.of("/colunas/", "/blog/"), List.of("mega-sena", "quina")),
                new RankProperties.Rank(0.6, size, QUOTA)));
    }

    private static SourceItem item(String title, String source, String link) {
        return new SourceItem(title, "", source, link, Instant.parse("2026-12-19T08:00:00Z"), source);
    }

    /** Notícia com n veículos distintos (e extra itens repetindo o 1º veículo). */
    private static Story story(String category, int sources, int extra, String tag) {
        List<SourceItem> items = new ArrayList<>();
        for (int i = 0; i < sources + extra; i++) {
            items.add(item(tag + i, "v" + (i < sources ? i : 0), "https://example.org/" + tag + i));
        }
        return new Story(category, items);
    }

    @Test
    void filtersOpinionColumnsAndLotteriesOnly() {
        var column = item("Texto do colunista", "Folha", "https://www1.folha.uol.com.br/colunas/fulano/2026/12/texto.shtml");
        var lottery = item("Resultado da MEGA-SENA concurso 2900", "G1", "https://g1.globo.com/x");
        var machine = item("Máquina de café explode em fábrica", "G1", "https://g1.globo.com/y");
        var normal = item("Explosão na Sérvia deixa 11 mortos", "G1", "https://g1.globo.com/z");

        assertThat(ranker(10).filter(List.of(column, lottery, machine, normal))).containsExactly(machine, normal);
    }

    @Test
    void needsTwoSourcesExceptCuriosities() {
        var oneSourceWorld = new Story("world", List.of(item("a", "G1", "l1"), item("b", "G1", "l2"), item("c", "G1", "l3")));
        var oneSourceCuriosity = story("curiosities", 1, 0, "c");

        assertThat(ranker(10).rank(List.of(oneSourceWorld, oneSourceCuriosity))).containsExactly(oneSourceCuriosity);
    }

    @Test
    void ordersBySourcesThenItemsThenLatest() {
        var fiveItems = story("world", 4, 1, "a");
        var sixItems = story("brazil", 4, 2, "b");
        var moreSources = story("politics", 5, 0, "c");
        var older = new Story("accidents", List.of(
                new SourceItem("x", "", "v0", "l", Instant.parse("2026-12-18T10:00:00Z"), "f"),
                new SourceItem("y", "", "v1", "l", null, "f")));
        var newer = story("curiosities", 2, 0, "d");

        assertThat(ranker(10).rank(List.of(older, fiveItems, newer, sixItems, moreSources)))
                .containsExactly(moreSources, sixItems, fiveItems, newer, older);
    }

    @Test
    void fullCategoryGivesWayToOthers() {
        var p1 = story("politics", 9, 0, "p1");
        var p2 = story("politics", 8, 0, "p2");
        var p3 = story("politics", 7, 0, "p3");
        var p4 = story("politics", 6, 0, "p4");
        var w = story("world", 2, 0, "w");

        assertThat(ranker(3).rank(List.of(p1, p2, p3, p4, w))).containsExactly(p1, p2, w);
    }

    @Test
    void emptyCategorySlotGoesToBestRemaining() {
        var p1 = story("politics", 9, 0, "p1");
        var p2 = story("politics", 8, 0, "p2");
        var p3 = story("politics", 7, 0, "p3");

        assertThat(ranker(3).rank(List.of(p3, p1, p2))).containsExactly(p1, p2, p3);
    }
}
