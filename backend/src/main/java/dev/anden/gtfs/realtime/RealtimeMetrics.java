package dev.anden.gtfs.realtime;

import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.binder.MeterBinder;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import org.springframework.stereotype.Component;

/**
 * Gauges with the state of each feed, read from the current snapshot, tagged with {@code feed}:
 *
 * <ul>
 *   <li>{@code anden.realtime.feed.age}: seconds since Renfe produced the data in use (NaN before
 *       the first read);
 *   <li>{@code anden.realtime.feed.entities}: trains, trip updates or alerts in that data;
 *   <li>{@code anden.realtime.feed.failures}: failed reads since the last success.
 * </ul>
 *
 * The counter {@code anden.realtime.reads} (by {@code feed} and {@code outcome}) is kept by {@link
 * RealtimeFeeds}.
 */
@Component
class RealtimeMetrics implements MeterBinder {

  private final RealtimeFeeds feeds;
  private final Clock clock;

  RealtimeMetrics(RealtimeFeeds feeds, Clock clock) {
    this.feeds = feeds;
    this.clock = clock;
  }

  @Override
  public void bindTo(MeterRegistry registry) {
    for (FeedKind kind : FeedKind.values()) {
      Gauge.builder("anden.realtime.feed.age", this, m -> m.ageSeconds(kind))
          .description("Seconds since Renfe produced the data in use")
          .baseUnit("seconds")
          .tag("feed", kind.id())
          .register(registry);
      Gauge.builder("anden.realtime.feed.entities", this, m -> m.status(kind).entities())
          .description("Entities in the data in use")
          .tag("feed", kind.id())
          .register(registry);
      Gauge.builder("anden.realtime.feed.failures", this, m -> m.status(kind).consecutiveFailures())
          .description("Failed reads since the last success")
          .tag("feed", kind.id())
          .register(registry);
    }
  }

  private FeedStatus status(FeedKind kind) {
    return feeds.snapshot().status(kind);
  }

  private double ageSeconds(FeedKind kind) {
    Instant produced = status(kind).feedTimestamp();
    return produced == null
        ? Double.NaN
        : Duration.between(produced, clock.instant()).toMillis() / 1000.0;
  }
}
