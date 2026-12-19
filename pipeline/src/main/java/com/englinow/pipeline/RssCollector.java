package com.englinow.pipeline;

import com.rometools.rome.feed.synd.SyndEntry;
import com.rometools.rome.io.SyndFeedInput;
import com.rometools.rome.io.XmlReader;
import java.io.ByteArrayInputStream;
import java.net.http.HttpClient;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.springframework.web.util.HtmlUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/** Coleta dos RSS (spike 01): limpa, normaliza o veículo, janela de 24h e sem título repetido. */
@Component
@EnableConfigurationProperties(CollectProperties.class)
public class RssCollector {

    static final int ATTEMPTS = 3;
    static final int SUMMARY_MAX = 300;
    private static final Logger log = LoggerFactory.getLogger(RssCollector.class);

    private final RestClient http;
    private final CollectProperties props;
    private final Map<String, String> aliases = new HashMap<>();

    public RssCollector(RestClient.Builder builder, CollectProperties props) {
        var factory = new JdkClientHttpRequestFactory(HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1).followRedirects(HttpClient.Redirect.NORMAL)
                .connectTimeout(Duration.ofSeconds(15)).build());
        factory.setReadTimeout(Duration.ofSeconds(15));
        this.http = builder.clone().requestFactory(factory)
                .defaultHeader("User-Agent", "englinow/0.1 (+https://github.com/eduardofabrii/englinow)").build();
        this.props = props;
        props.sources().forEach(s -> {
            aliases.put(s.name().toLowerCase(Locale.ROOT), s.name());
            s.aliases().forEach(a -> aliases.put(a.toLowerCase(Locale.ROOT), s.name()));
        });
    }

    /** Lança IllegalStateException se menos da metade dos feeds responder. */
    public List<SourceItem> collect(Instant now) {
        List<SourceItem> items = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        int ok = 0;
        for (var feed : props.feeds()) {
            List<SyndEntry> entries;
            try {
                entries = fetch(feed);
                ok++;
            } catch (Exception e) {
                log.warn("Feed com falha depois de {} tentativas: {} ({})", ATTEMPTS, feed.name(), e.toString());
                continue;
            }
            int n = 0;
            for (var e : entries) {
                var item = toItem(feed, e);
                if (item == null || (item.publishedAt() != null && item.publishedAt().isBefore(now.minus(Duration.ofHours(24))))) {
                    continue;
                }
                if (seen.add(item.title().toLowerCase(Locale.ROOT))) {
                    items.add(item);
                    n++;
                }
            }
            log.info("Feed {}: {} itens", feed.name(), n);
        }
        if (ok * 2 < props.feeds().size()) {
            throw new IllegalStateException("Só " + ok + " de " + props.feeds().size() + " feeds responderam");
        }
        log.info("Coleta: {} itens de {} feeds", items.size(), ok);
        return items;
    }

    private List<SyndEntry> fetch(CollectProperties.Feed feed) throws InterruptedException {
        for (int attempt = 1; ; attempt++) {
            try {
                byte[] body = http.get().uri(feed.url()).retrieve().body(byte[].class);
                return new SyndFeedInput().build(new XmlReader(new ByteArrayInputStream(body))).getEntries();
            } catch (Exception e) {
                if (attempt == ATTEMPTS) {
                    throw new IllegalStateException(e);
                }
                Thread.sleep(props.retryWait().multipliedBy(1L << (attempt - 1))); // 2 s, depois 4 s
            }
        }
    }

    private SourceItem toItem(CollectProperties.Feed feed, SyndEntry e) {
        String title = clean(e.getTitle());
        String source = feed.name();
        String summary = "";
        if (feed.googleNews()) {
            if (e.getSource() != null && e.getSource().getTitle() != null) {
                source = e.getSource().getTitle().strip();
            }
            title = title.endsWith(" - " + source) ? title.substring(0, title.length() - source.length() - 3).strip() : title;
            // no Google News a chamada só repete títulos relacionados
        } else if (e.getDescription() != null) {
            summary = clean(e.getDescription().getValue());
            summary = summary.length() > SUMMARY_MAX ? summary.substring(0, SUMMARY_MAX) : summary;
        }
        if (title.isEmpty()) {
            return null;
        }
        source = aliases.getOrDefault(source.toLowerCase(Locale.ROOT), source);
        var date = e.getPublishedDate() != null ? e.getPublishedDate() : e.getUpdatedDate();
        return new SourceItem(title, summary, source, e.getLink(), date == null ? null : date.toInstant(), feed.name());
    }

    /** Tira tags, decodifica entidades e junta espaços. */
    static String clean(String s) {
        if (s == null) {
            return "";
        }
        return HtmlUtils.htmlUnescape(s.replaceAll("<[^>]+>", " ")).replaceAll("\\s+", " ").strip();
    }
}
