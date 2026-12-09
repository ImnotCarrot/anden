package dev.anden.gtfs.realtime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;

import dev.anden.gtfs.realtime.RealtimeFeedsTest.MutableClock;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.time.Duration;
import java.time.Instant;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class RealtimeMetricsTest {

  static final Instant NOW = Instant.parse("2026-12-09T10:00:00Z");

  private final RealtimeFeeds feeds = mock(RealtimeFeeds.class);
  private final MutableClock clock = new MutableClock(NOW);
  private final SimpleMeterRegistry registry = new SimpleMeterRegistry();

  private double gauge(String name, FeedKind kind) {
    return registry.get(name).tag("feed", kind.id()).gauge().value();
  }

  @Test
  void reportsTheStateOfEachFeed() {
    Map<FeedKind, FeedStatus> statuses = new EnumMap<>(FeedKind.class);
    statuses.put(
        FeedKind.VEHICLE_POSITIONS,
        new FeedStatus(FeedKind.VEHICLE_POSITIONS, NOW.minusSeconds(12), NOW, NOW, 0, null, 414));
    statuses.put(
        FeedKind.TRIP_UPDATES,
        new FeedStatus(FeedKind.TRIP_UPDATES, null, null, NOW, 2, "HTTP 503", 0));
    statuses.put(FeedKind.ALERTS, FeedStatus.never(FeedKind.ALERTS));
    given(feeds.snapshot())
        .willReturn(new RealtimeSnapshot(NOW, statuses, List.of(), Map.of(), List.of()));

    new RealtimeMetrics(feeds, clock).bindTo(registry);
    clock.advance(Duration.ofSeconds(3));

    assertThat(gauge("anden.realtime.feed.age", FeedKind.VEHICLE_POSITIONS)).isEqualTo(15.0);
    assertThat(gauge("anden.realtime.feed.entities", FeedKind.VEHICLE_POSITIONS)).isEqualTo(414);
    assertThat(gauge("anden.realtime.feed.failures", FeedKind.TRIP_UPDATES)).isEqualTo(2);
    assertThat(gauge("anden.realtime.feed.age", FeedKind.ALERTS)).isNaN();
  }
}
