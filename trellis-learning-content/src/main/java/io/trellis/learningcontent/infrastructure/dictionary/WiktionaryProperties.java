package io.trellis.learningcontent.infrastructure.dictionary;

import java.net.URI;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * How tapped words are looked up.
 *
 * @param userAgent names this installation to Wikimedia, with a way to reach it
 * @param timeout for all the requests of one tap together
 */
@ConfigurationProperties("trellis.dictionary.wiktionary")
public record WiktionaryProperties(
    URI baseUrl,
    String userAgent,
    Duration connectTimeout,
    Duration timeout,
    int cacheSize,
    Duration cacheTtl) {}
