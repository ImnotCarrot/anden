package dev.anden.gtfs.realtime;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.HealthIndicator;
import org.springframework.boot.health.contributor.Status;
import org.springframework.stereotype.Component;

/**
 * The {@code realtime} component of {@code /actuator/health}. {@code DEGRADED} when the data of a
 * feed is older than {@code anden.realtime.stale-after} (5 min): the API keeps answering with the
 * last data, so the service is not down, but its trains may be out of date. {@code UNKNOWN} when
 * polling is turned off.
 */
@Component("realtime")
class RealtimeHealthIndicator implements HealthIndicator {

  static final Status DEGRADED = new Status("DEGRADED", "Realtime data is out of date");

  private final RealtimeFeeds feeds;
  private final RealtimeProperties properties;
  private final Clock clock;

  /** Before the first read, a feed is only stale once this long has passed since startup. */
  private final Instant startedAt;

  RealtimeHealthIndicator(RealtimeFeeds feeds, RealtimeProperties properties, Clock clock) {
    this.feeds = feeds;
    this.properties = properties;
    this.clock = clock;
    this.startedAt = clock.instant();
  }

  @Override
  public Health health() {
    if (!properties.polling()) {
      return Health.unknown().withDetail("polling", false).build();
    }
    Instant now = clock.instant();
    RealtimeSnapshot snapshot = feeds.snapshot();
    boolean stale = false;
    Health.Builder health = Health.up();
    for (FeedKind kind : FeedKind.values()) {
      FeedStatus status = snapshot.status(kind);
      Instant freshAsOf = freshAsOf(status);
      boolean feedStale = Duration.between(freshAsOf, now).compareTo(properties.staleAfter()) > 0;
      stale |= feedStale;
      health.withDetail(kind.id(), details(status, now, feedStale));
    }
    return stale ? health.status(DEGRADED).build() : health.build();
  }

  /** When Renfe produced the data, or the last read if the feed has no timestamp. */
  private Instant freshAsOf(FeedStatus status) {
    if (status.feedTimestamp() != null) {
      return status.feedTimestamp();
    }
    return status.lastSuccessAt() != null ? status.lastSuccessAt() : startedAt;
  }

  private static Map<String, Object> details(FeedStatus status, Instant now, boolean stale) {
    Map<String, Object> details = new LinkedHashMap<>();
    details.put("stale", stale);
    details.put("feedTimestamp", status.feedTimestamp());
    details.put(
        "ageSeconds",
        status.feedTimestamp() == null
            ? null
            : Duration.between(status.feedTimestamp(), now).toSeconds());
    details.put("lastSuccessAt", status.lastSuccessAt());
    details.put("entities", status.entities());
    details.put("consecutiveFailures", status.consecutiveFailures());
    details.put("lastError", status.lastError());
    return details;
  }
}
