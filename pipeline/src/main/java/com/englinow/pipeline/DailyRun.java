package com.englinow.pipeline;

import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/** Execução diária. Uma exceção aqui encerra a JVM com código 1 e o job fica vermelho. */
@Component
@ConditionalOnProperty(name = "englinow.run", havingValue = "true", matchIfMissing = true)
public class DailyRun implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DailyRun.class);

    private final RssCollector collector;
    private final Ranker ranker;
    private final RankProperties rankProps;
    private final FactStage factStage;
    private final AiClient ai;
    private final ContentExporter exporter;

    public DailyRun(RssCollector collector, Ranker ranker, RankProperties rankProps, FactStage factStage, AiClient ai,
                    ContentExporter exporter) {
        this.factStage = factStage;
        this.collector = collector;
        this.ranker = ranker;
        this.rankProps = rankProps;
        this.ai = ai;
        this.exporter = exporter;
    }

    @Override
    public void run(String... args) throws Exception {
        Instant now = Instant.now();
        var items = ranker.filter(collector.collect(now));
        var stories = ranker.rank(ai.cluster(items, rankProps.rank().sim()));
        log.info("Notícias do dia ({} itens depois do filtro):", items.size());
        for (int i = 0; i < stories.size(); i++) {
            var s = stories.get(i);
            log.info("{}. [{}] {} veículos ({}): {}", i + 1, s.category(), s.sourceCount(),
                    s.items().stream().map(SourceItem::source).distinct().collect(Collectors.joining(", ")),
                    s.items().stream().map(SourceItem::title).limit(3).collect(Collectors.joining(" | ")));
        }
        var kept = factStage.run(stories);
        log.info("Corte B: {} de {} notícias mantidas", kept.size(), stories.size());
        // shortcut: notícia fixa; a change ai-generate troca pelas notícias mantidas no corte B

        String title = "englinow is live";
        List<String> facts = List.of("The englinow website was published for the first time.",
                "It will show daily news in English at three levels.");
        var levels = ai.rewrite(title, facts);
        var vocabulary = List.of(
                new ContentExporter.Word("publish", "to make something ready for people to see", "publicar"),
                new ContentExporter.Word("daily", "every day", "diário"));
        var news = new ContentExporter.News(ContentExporter.slug(now, title), title,
                "The englinow website is online and will show daily news in English at three levels.",
                "curiosities", false, now, now,
                List.of(new ContentExporter.Source("englinow", "https://github.com/eduardofabrii/englinow")), null,
                Map.of("A2", level(levels.a2(), vocabulary),
                        "B1", level(levels.b1(), vocabulary),
                        "B2", level(levels.b2(), vocabulary)));
        exporter.export(List.of(news));
        System.out.println("Exportado: " + news.slug());
    }

    /** O ai-service devolve um texto só; o contrato pede parágrafos (separados por linha em branco). */
    static ContentExporter.Level level(String text, List<ContentExporter.Word> vocabulary) {
        var paragraphs = Arrays.stream(text.split("\\n\\s*\\n")).map(String::strip).filter(p -> !p.isEmpty()).toList();
        return new ContentExporter.Level(paragraphs, null, vocabulary);
    }
}
