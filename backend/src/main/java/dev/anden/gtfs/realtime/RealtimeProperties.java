package dev.anden.gtfs.realtime;

import java.net.URI;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Settings under {@code anden.realtime.*}.
 *
 * @param baseUrl where the three {@code .pb} feeds live
 * @param polling read the feeds periodically; false leaves the snapshot empty (tests)
 * @param interval minimum time between two reads of the same feed; the feed's own {@code max-age}
 *     is respected if it is longer
 * @param maxBackoff longest wait after repeated failures
 * @param userAgent identifies anden to the data provider
 * @param timeout connect and request timeout of each read
 * @param staleAfter a feed whose data is older than this makes the health {@code DEGRADED}
 */
@ConfigurationProperties("anden.realtime")
public record RealtimeProperties(
    @DefaultValue("https://gtfsrt.renfe.com/") URI baseUrl,
    @DefaultValue("true") boolean polling,
    @DefaultValue("30s") Duration interval,
    @DefaultValue("5m") Duration maxBackoff,
    @DefaultValue("anden/0.1 (+https://github.com/ImnotCarrot/anden)") String userAgent,
    @DefaultValue("10s") Duration timeout,
    @DefaultValue("5m") Duration staleAfter) {

  URI url(FeedKind kind) {
    return baseUrl.resolve(kind.path());
  }
}
