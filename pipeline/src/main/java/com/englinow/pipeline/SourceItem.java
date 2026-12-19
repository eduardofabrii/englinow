package com.englinow.pipeline;

import java.time.Instant;

/** Um item de RSS: só título, chamada e link, nunca a matéria. publishedAt pode ser null (feed sem data). */
public record SourceItem(String title, String summary, String source, String link, Instant publishedAt, String feed) {}
