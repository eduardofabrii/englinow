package com.englinow.pipeline;

import java.time.Duration;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/** englinow.feeds e englinow.sources do application.yaml. */
@ConfigurationProperties("englinow")
public record CollectProperties(List<Feed> feeds, List<Source> sources, @DefaultValue("2s") Duration retryWait) {

    public record Feed(String name, String url, boolean googleNews) {}

    public record Source(String name, List<String> aliases) {}
}
