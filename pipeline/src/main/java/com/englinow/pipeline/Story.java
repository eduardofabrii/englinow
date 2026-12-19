package com.englinow.pipeline;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/** Uma notícia: os itens de vários veículos sobre o mesmo fato. */
public record Story(String category, List<SourceItem> items) {

    public long sourceCount() {
        return items.stream().map(SourceItem::source).distinct().count();
    }

    /** null se nenhum item tem data. */
    public Instant latest() {
        return items.stream().map(SourceItem::publishedAt).filter(Objects::nonNull).max(Comparator.naturalOrder()).orElse(null);
    }
}
