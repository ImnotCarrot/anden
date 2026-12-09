package dev.anden.gtfs.realtime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;

import dev.anden.gtfs.realtime.RealtimeFeedsTest.MutableClock;
import java.net.URI;
import java.time.Duration;
import java.time.Instant;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.Status;

class RealtimeHealthIndicatorTest {

  static final Instant START = Instant.parse("2026-12-09T10:00:00Z");

  private final MutableClock clock = new MutableClock(START);
  private final RealtimeFeeds feeds = mock(RealtimeFeeds.class);

  static RealtimeProperties properties(boolean polling) {
    return new RealtimeProperties(
        URI.create("https://example.test/"),
        polling,
        Duration.ofSeconds(30),
        Duration.ofMinutes(5),
        "anden-test",
        Duration.ofSeconds(2),
        Duration.ofMinutes(5));
  }

  private RealtimeHealthIndicator indicator() {
    return new RealtimeHealthIndicator(feeds, properties(true), clock);
  }

  /** Every feed read at {@code readAt}, with data Renfe produced at {@code producedAt}. */
  private void feedsProducedAt(Instant producedAt, Instant readAt) {
    Map<FeedKind, FeedStatus> statuses = new EnumMap<>(FeedKind.class);
    for (FeedKind kind : FeedKind.values()) {
      statuses.put(kind, new FeedStatus(kind, producedAt, readAt, readAt, 0, null, 400));
    }
    given(feeds.snapshot())
        .willReturn(new RealtimeSnapshot(readAt, statuses, List.of(), Map.of(), List.of()));
  }

  @Test
  void isUpWhileTheDataIsRecent() {
    feedsProducedAt(START.minusSeconds(20), START);
    clock.advance(Duration.ofMinutes(4));

    Health health = indicator().health();

    assertThat(health.getStatus()).isEqualTo(Status.UP);
    assertThat(health.getDetails()).containsOnlyKeys("vehicle_positions", "trip_updates", "alerts");
    assertThat(health.getDetails().get("trip_updates"))
        .asInstanceOf(org.assertj.core.api.InstanceOfAssertFactories.MAP)
        .containsEntry("stale", false)
        .containsEntry("ageSeconds", 260L)
        .containsEntry("entities", 400)
        .containsEntry("lastError", null);
  }

  @Test
  void isDegradedWhenAFeedHasNotBeenUpdatedForFiveMinutes() {
    Map<FeedKind, FeedStatus> statuses = new EnumMap<>(FeedKind.class);
    Instant recent = START.plusSeconds(300);
    for (FeedKind kind : FeedKind.values()) {
      statuses.put(kind, new FeedStatus(kind, recent, recent, recent, 0, null, 400));
    }
    // Trip updates keep failing: their last data is from START.
    statuses.put(
        FeedKind.TRIP_UPDATES,
        new FeedStatus(
            FeedKind.TRIP_UPDATES, START, START, recent, 4, "HTTP 503 from trip_updates.pb", 415));
    given(feeds.snapshot())
        .willReturn(new RealtimeSnapshot(recent, statuses, List.of(), Map.of(), List.of()));
    clock.advance(Duration.ofSeconds(301));

    Health health = indicator().health();

    assertThat(health.getStatus()).isEqualTo(RealtimeHealthIndicator.DEGRADED);
    assertThat(health.getDetails().get("trip_updates"))
        .asInstanceOf(org.assertj.core.api.InstanceOfAssertFactories.MAP)
        .containsEntry("stale", true)
        .containsEntry("consecutiveFailures", 4)
        .containsEntry("lastError", "HTTP 503 from trip_updates.pb");
    assertThat(health.getDetails().get("alerts"))
        .asInstanceOf(org.assertj.core.api.InstanceOfAssertFactories.MAP)
        .containsEntry("stale", false);
  }

  @Test
  void givesTheFeedsFiveMinutesAfterStartupBeforeTheFirstRead() {
    given(feeds.snapshot()).willReturn(RealtimeSnapshot.empty(START));
    RealtimeHealthIndicator indicator = indicator();

    clock.advance(Duration.ofMinutes(5));
    assertThat(indicator.health().getStatus()).isEqualTo(Status.UP);

    clock.advance(Duration.ofSeconds(1));
    assertThat(indicator.health().getStatus()).isEqualTo(RealtimeHealthIndicator.DEGRADED);
  }

  @Test
  void isUnknownWhenPollingIsOff() {
    Health health = new RealtimeHealthIndicator(feeds, properties(false), clock).health();

    assertThat(health.getStatus()).isEqualTo(Status.UNKNOWN);
    assertThat(health.getDetails()).containsEntry("polling", false);
  }
}
