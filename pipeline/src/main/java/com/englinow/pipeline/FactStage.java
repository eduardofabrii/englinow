package com.englinow.pipeline;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpServerErrorException;

/** Fatos de cada notícia do ranking (ai-service) e o corte B. Uma notícia que falha não derruba as outras. */
@Component
public class FactStage {

    public record Extracted(Story story, AiClient.Facts facts) {}

    private static final Logger log = LoggerFactory.getLogger(FactStage.class);

    private final AiClient ai;

    public FactStage(AiClient ai) {
        this.ai = ai;
    }

    /** Lança IllegalStateException se a extração falhar para todas as notícias (chave errada, cota esgotada). */
    public List<Extracted> run(List<Story> stories) {
        List<Extracted> kept = new ArrayList<>();
        int failed = 0;
        for (var story : stories) {
            String headline = story.items().getFirst().title();
            AiClient.Facts facts;
            try {
                facts = ai.facts(story);
            } catch (RuntimeException e) {
                // shortcut: sem chave de LLM (503) a etapa é pulada, porque o site ainda publica a notícia fixa;
                // quando a ai-generate depender dos fatos, voltar a falhar aqui.
                if (e instanceof HttpServerErrorException h && h.getStatusCode().value() == 503) {
                    log.warn("Sem chave de LLM no ai-service: extração de fatos pulada");
                    return List.of();
                }
                failed++;
                log.warn("Fatos com falha: {} ({})", headline, e.getMessage());
                continue;
            }
            boolean keep = keep(story, facts);
            log.info("{} [{}{}] {} fatos, {} confirmados, {}: {}", keep ? "MANTIDA" : "DESCARTADA", facts.category(),
                    facts.sensitive() ? ", sensível" : "", facts.facts().size(), confirmed(story, facts),
                    facts.model(), headline);
            facts.facts().forEach(f -> log.info("   - {} {}", f.text(), f.sources()));
            if (keep) {
                kept.add(new Extracted(story, facts));
            }
        }
        if (!stories.isEmpty() && failed == stories.size()) {
            throw new IllegalStateException("A extração de fatos falhou para todas as " + failed + " notícias");
        }
        return kept;
    }

    /**
     * Corte B (spike 01): 1+ fato afirmado por 2+ veículos da notícia e 3+ fatos com algum veículo da notícia.
     * Curiosidade de 1 veículo fica fora do corte. Veículo citado pelo LLM que não está na notícia não conta.
     * shortcut: "fato principal" = qualquer fato confirmado (no spike foi sempre o da manchete); o LLM marca o principal se um eval pedir.
     */
    static boolean keep(Story story, AiClient.Facts facts) {
        if (story.sourceCount() == 1 && "curiosities".equals(facts.category())) {
            return true;
        }
        var real = sources(story);
        long withSource = facts.facts().stream().filter(f -> f.sources().stream().anyMatch(real::contains)).count();
        return confirmed(story, facts) >= 1 && withSource >= 3;
    }

    static long confirmed(Story story, AiClient.Facts facts) {
        var real = sources(story);
        return facts.facts().stream().filter(f -> f.sources().stream().filter(real::contains).distinct().count() >= 2).count();
    }

    private static Set<String> sources(Story story) {
        return story.items().stream().map(SourceItem::source).collect(Collectors.toSet());
    }
}
