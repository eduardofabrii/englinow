package com.englinow.pipeline;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/** Execução diária. Uma exceção aqui encerra a JVM com código 1 e o job fica vermelho. */
@Component
@ConditionalOnProperty(name = "englinow.run", havingValue = "true", matchIfMissing = true)
public class DailyRun implements CommandLineRunner {

    private final AiClient ai;
    private final ContentExporter exporter;

    public DailyRun(AiClient ai, ContentExporter exporter) {
        this.ai = ai;
        this.exporter = exporter;
    }

    @Override
    public void run(String... args) throws Exception {
        // shortcut: notícia fixa; a change collect troca pelos itens do RSS
        Instant now = Instant.now();
        String title = "englinow is live";
        List<String> facts = List.of("The englinow website was published for the first time.",
                "It will show daily news in English at three levels.");
        var levels = ai.rewrite(title, facts);
        var news = new ContentExporter.News(ContentExporter.slug(now, title), title, now, now,
                List.of(new ContentExporter.Source("englinow", "https://github.com/eduardofabrii/englinow")),
                Map.of("A2", new ContentExporter.Level(levels.a2()),
                        "B1", new ContentExporter.Level(levels.b1()),
                        "B2", new ContentExporter.Level(levels.b2())));
        exporter.export(List.of(news));
        System.out.println("Exportado: " + news.slug());
    }
}
