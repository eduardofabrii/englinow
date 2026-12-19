package com.englinow.pipeline;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;

/** Feeds servidos por um HTTP local: testa o caminho real (download, Rome, limpeza, retry). */
class RssCollectorTest {

    private static final Instant NOW = Instant.parse("2026-12-19T09:00:00Z");
    private final HttpServer server = start();
    private final Map<String, AtomicInteger> hits = new ConcurrentHashMap<>();

    private static HttpServer start() {
        try {
            var s = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            s.start();
            return s;
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    @AfterEach
    void stop() {
        server.stop(0);
    }

    /** Serve as respostas em ordem; a última se repete. Cada resposta: arquivo em feeds/, "500" ou "lixo". */
    private CollectProperties.Feed feed(String name, boolean googleNews, String... responses) {
        hits.put(name, new AtomicInteger());
        server.createContext("/" + name, ex -> {
            int i = Math.min(hits.get(name).getAndIncrement(), responses.length - 1);
            String r = responses[i];
            byte[] body = switch (r) {
                case "500" -> new byte[0];
                case "lixo" -> "<rss><channel><item>".getBytes();
                default -> Files.readAllBytes(Path.of("src/test/resources/feeds/" + r));
            };
            ex.sendResponseHeaders(r.equals("500") ? 500 : 200, body.length == 0 ? -1 : body.length);
            ex.getResponseBody().write(body);
            ex.close();
        });
        return new CollectProperties.Feed(name, "http://127.0.0.1:" + server.getAddress().getPort() + "/" + name, googleNews);
    }

    private RssCollector collector(List<CollectProperties.Feed> feeds) {
        var sources = List.of(new CollectProperties.Source("Folha", List.of("folha de s.paulo")),
                new CollectProperties.Source("BBC World", List.of("bbc news")));
        return new RssCollector(RestClient.builder(), new CollectProperties(feeds, sources, Duration.ofMillis(1)));
    }

    @Test
    void cleansFiltersAndNormalizes() {
        var items = collector(List.of(feed("folha", false, "direct.xml"), feed("gn", true, "gnews.xml"))).collect(NOW);

        assertThat(items).extracting(SourceItem::title)
                .containsExactly("Governo anuncia & detalha pacote", "Sem data", "EXPLOSÃO NA SÉRVIA", "Shutdown nos EUA");
        var first = items.get(0);
        assertThat(first.summary()).isEqualTo("O governo anunciou hoje o pacote & os detalhes.");
        assertThat(first.source()).isEqualTo("Folha");
        assertThat(first.publishedAt()).isEqualTo(Instant.parse("2026-12-19T08:00:00Z"));
        assertThat(items.get(1).publishedAt()).isNull();
        // "Explosão na Sérvia" do Google News repete o título do feed direto (sem diferenciar maiúsculas): fica o primeiro
        assertThat(items.get(2).feed()).isEqualTo("folha");
        var gn = items.get(3);
        assertThat(gn.source()).isEqualTo("BBC World");
        assertThat(gn.summary()).isEmpty();
        assertThat(gn.link()).isEqualTo("https://news.google.com/b");
    }

    @Test
    void googleNewsTakesSourceFromTheSourceElement() {
        var items = collector(List.of(feed("gn", true, "gnews.xml"))).collect(NOW);

        assertThat(items.get(0).title()).isEqualTo("Explosão na Sérvia");
        assertThat(items.get(0).source()).isEqualTo("Folha");
    }

    @Test
    void summaryIsCappedAt300Chars() {
        var items = collector(List.of(feed("long", false, "long.xml"))).collect(NOW);

        assertThat(items.get(0).summary()).hasSize(RssCollector.SUMMARY_MAX).startsWith("palavra palavra");
    }

    @Test
    void retriesAPassingFailure() {
        var items = collector(List.of(feed("folha", false, "500", "direct.xml"))).collect(NOW);

        assertThat(items).isNotEmpty();
        assertThat(hits.get("folha")).hasValue(2);
    }

    @Test
    void skipsAFeedWithInvalidXmlAfterThreeAttempts() {
        var items = collector(List.of(feed("bad", false, "lixo"), feed("folha", false, "direct.xml"))).collect(NOW);

        assertThat(hits.get("bad")).hasValue(RssCollector.ATTEMPTS);
        assertThat(items).extracting(SourceItem::feed).containsOnly("folha");
    }

    @Test
    void failsWhenLessThanHalfTheFeedsRespond() {
        List<CollectProperties.Feed> feeds = new ArrayList<>();
        for (int i = 0; i < 9; i++) {
            feeds.add(i < 5 ? feed("down" + i, false, "500") : feed("up" + i, false, "direct.xml"));
        }

        assertThatThrownBy(() -> collector(feeds).collect(NOW))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("4 de 9");
    }

    @Test
    void halfTheFeedsIsStillOk() {
        var feeds = List.of(feed("down", false, "500"), feed("up", false, "direct.xml"));

        assertThat(collector(feeds).collect(NOW)).isNotEmpty();
    }
}
