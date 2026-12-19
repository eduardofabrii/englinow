package com.englinow.pipeline;

import java.util.List;
import java.util.Map;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** englinow.filter e englinow.rank do application.yaml. */
@ConfigurationProperties("englinow")
public record RankProperties(Filter filter, Rank rank) {

    /** Trechos de link (colunas, blogs) e palavras de título (loterias) que tiram o item do agrupamento. */
    public record Filter(List<String> links, List<String> titleWords) {}

    /** sim: corte de similaridade do agrupamento; quota: máximo de notícias por categoria. */
    public record Rank(double sim, int size, Map<String, Integer> quota) {}
}
