package com.englinow.pipeline;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.stereotype.Component;

/** Filtro de opinião e loteria antes do agrupamento, e o ranking das notícias do dia com cotas por categoria. */
@Component
@EnableConfigurationProperties(RankProperties.class)
public class Ranker {

    static final Comparator<Story> ORDER = Comparator.comparingLong(Story::sourceCount)
            .thenComparingInt(s -> s.items().size())
            .thenComparing(Story::latest, Comparator.nullsFirst(Comparator.<Instant>naturalOrder()))
            .reversed();

    private final RankProperties props;
    private final Pattern titleWords;

    public Ranker(RankProperties props) {
        this.props = props;
        // palavra inteira: "quina" não pode pegar "máquina"
        this.titleWords = Pattern.compile(props.filter().titleWords().stream().map(Pattern::quote)
                .collect(Collectors.joining("|", "(?iu)(?<![\\p{L}\\p{N}])(", ")(?![\\p{L}\\p{N}])")));
    }

    public List<SourceItem> filter(List<SourceItem> items) {
        return items.stream().filter(i -> !inLink(i.link()) && !titleWords.matcher(i.title()).find()).toList();
    }

    private boolean inLink(String link) {
        String lower = link == null ? "" : link.toLowerCase(Locale.ROOT);
        return props.filter().links().stream().anyMatch(p -> lower.contains(p.toLowerCase(Locale.ROOT)));
    }

    public List<Story> rank(List<Story> stories) {
        var candidates = stories.stream()
                .filter(s -> s.sourceCount() >= 2 || s.category().equals("curiosities"))
                .sorted(ORDER).toList();
        int size = props.rank().size();
        List<Story> chosen = new ArrayList<>();
        Map<String, Integer> used = new HashMap<>();
        for (var s : candidates) { // 1ª passada: respeita a cota de cada categoria
            if (chosen.size() < size && used.getOrDefault(s.category(), 0) < props.rank().quota().getOrDefault(s.category(), 0)) {
                chosen.add(s);
                used.merge(s.category(), 1, Integer::sum);
            }
        }
        for (var s : candidates) { // 2ª passada: vagas que sobraram vão para as melhores restantes
            if (chosen.size() < size && !chosen.contains(s)) {
                chosen.add(s);
            }
        }
        return chosen.stream().sorted(ORDER).toList();
    }
}
