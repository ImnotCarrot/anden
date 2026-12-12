package dev.anden.gtfs.realtime;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;
import static org.assertj.core.api.Assertions.assertThat;

import com.github.tomakehurst.wiremock.junit5.WireMockExtension;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

class RealtimeFeedsTest {

  private static final Instant START = Instant.parse("2026-12-07T17:04:00Z");

  @RegisterExtension
  static WireMockExtension renfe =
      WireMockExtension.newInstance().options(wireMockConfig().dynamicPort()).build();

  private final MutableClock clock = new MutableClock(START);
  private final List<Object> events = new ArrayList<>();
  private final SimpleMeterRegistry meters = new SimpleMeterRegistry();
  private RealtimeFeeds feeds;

  @BeforeEach
  void setUp() {
    RealtimeProperties properties = RealtimeFeedClientTest.properties(renfe.baseUrl());
    feeds =
        new RealtimeFeeds(
            new RealtimeFeedClient(properties, RealtimeFeedClientTest.ANDEN),
            properties,
            clock,
            events::add,
            meters);
    for (FeedKind kind : FeedKind.values()) {
      serve(kind);
    }
  }

  @Test
  void startsEmpty() {
    RealtimeSnapshot snapshot = feeds.snapshot();

    assertThat(snapshot.vehicles()).isEmpty();
    assertThat(snapshot.feeds().values()).allSatisfy(s -> assertThat(s.lastSuccessAt()).isNull());
  }

  @Test
  void readsTheThreeFeeds() {
    feeds.poll();

    RealtimeSnapshot snapshot = feeds.snapshot();
    assertThat(snapshot.vehicles()).hasSize(414);
    assertThat(snapshot.tripUpdates()).hasSize(415);
    assertThat(snapshot.alerts()).hasSize(71);
    assertThat(snapshot.status(FeedKind.TRIP_UPDATES))
        .isEqualTo(
            new FeedStatus(
                FeedKind.TRIP_UPDATES, Fixtures.TRIP_UPDATES_AT, START, START, 0, null, 415));
    assertThat(events).containsExactly(new RealtimeSnapshotUpdated(snapshot));
  }

  @Test
  void aFailingFeedDoesNotStopTheOthers() {
    renfe.stubFor(get("/trip_updates.pb").willReturn(aResponse().withStatus(503)));

    feeds.poll();

    RealtimeSnapshot snapshot = feeds.snapshot();
    assertThat(snapshot.vehicles()).hasSize(414);
    assertThat(snapshot.alerts()).hasSize(71);
    assertThat(snapshot.tripUpdates()).isEmpty();
    FeedStatus failed = snapshot.status(FeedKind.TRIP_UPDATES);
    assertThat(failed.consecutiveFailures()).isEqualTo(1);
    assertThat(failed.lastError()).contains("503");
    assertThat(failed.lastSuccessAt()).isNull();
    assertThat(failed.lastAttemptAt()).isEqualTo(START);
  }

  @Test
  void countsReadsByOutcome() {
    renfe.stubFor(get("/trip_updates.pb").willReturn(aResponse().withStatus(503)));
    feeds.poll();
    renfe.stubFor(get("/" + FeedKind.ALERTS.path()).willReturn(aResponse().withStatus(304)));
    clock.advance(Duration.ofSeconds(30));
    feeds.poll();

    assertThat(reads(FeedKind.VEHICLE_POSITIONS, "modified")).isEqualTo(2);
    assertThat(reads(FeedKind.TRIP_UPDATES, "error")).isEqualTo(1);
    assertThat(reads(FeedKind.ALERTS, "modified")).isEqualTo(1);
    assertThat(reads(FeedKind.ALERTS, "not_modified")).isEqualTo(1);
  }

  private double reads(FeedKind kind, String outcome) {
    var counter =
        meters
            .find("anden.realtime.reads")
            .tag("feed", kind.id())
            .tag("outcome", outcome)
            .counter();
    return counter == null ? 0 : counter.count();
  }

  @Test
  void waitsForTheIntervalBetweenReads() {
    feeds.poll();
    clock.advance(Duration.ofSeconds(29));
    feeds.poll();

    assertThat(requests(FeedKind.VEHICLE_POSITIONS)).isEqualTo(1);

    clock.advance(Duration.ofSeconds(1));
    feeds.poll();

    assertThat(requests(FeedKind.VEHICLE_POSITIONS)).isEqualTo(2);
  }

  @Test
  void respectsALongerMaxAge() {
    renfe.stubFor(
        get("/alerts.pb")
            .willReturn(
                aResponse()
                    .withHeader("Cache-Control", "max-age=120")
                    .withBody(Fixtures.bytes(FeedKind.ALERTS))));

    feeds.poll();
    clock.advance(Duration.ofSeconds(60));
    feeds.poll();

    assertThat(requests(FeedKind.ALERTS)).isEqualTo(1);
    assertThat(requests(FeedKind.VEHICLE_POSITIONS)).isEqualTo(2);
  }

  @Test
  void notModifiedKeepsTheDataWithoutPublishing() {
    feeds.poll();
    events.clear();
    for (FeedKind kind : FeedKind.values()) {
      renfe.stubFor(
          get("/" + kind.path())
              .withHeader("If-None-Match", equalTo(etag(kind)))
              .willReturn(aResponse().withStatus(304)));
    }

    clock.advance(Duration.ofSeconds(30));
    feeds.poll();

    RealtimeSnapshot snapshot = feeds.snapshot();
    assertThat(snapshot.vehicles()).hasSize(414);
    assertThat(snapshot.status(FeedKind.VEHICLE_POSITIONS).lastSuccessAt())
        .isEqualTo(START.plusSeconds(30));
    assertThat(snapshot.status(FeedKind.VEHICLE_POSITIONS).feedTimestamp())
        .isEqualTo(Fixtures.VEHICLES_AT);
    assertThat(events).isEmpty();
  }

  @Test
  void keepsTheLastDataAndBacksOffWhileAFeedFails() {
    feeds.poll();
    renfe.stubFor(get("/vehicle_positions.pb").willReturn(aResponse().withStatus(500)));

    clock.advance(Duration.ofSeconds(30));
    feeds.poll();
    assertThat(feeds.snapshot().vehicles()).hasSize(414);
    assertThat(feeds.snapshot().status(FeedKind.VEHICLE_POSITIONS).consecutiveFailures())
        .isEqualTo(1);

    // After one failure the next read waits 1 min instead of 30 s.
    clock.advance(Duration.ofSeconds(30));
    feeds.poll();
    assertThat(requests(FeedKind.VEHICLE_POSITIONS)).isEqualTo(2);

    clock.advance(Duration.ofSeconds(30));
    serve(FeedKind.VEHICLE_POSITIONS);
    feeds.poll();
    assertThat(requests(FeedKind.VEHICLE_POSITIONS)).isEqualTo(3);
    FeedStatus recovered = feeds.snapshot().status(FeedKind.VEHICLE_POSITIONS);
    assertThat(recovered.consecutiveFailures()).isZero();
    assertThat(recovered.lastError()).isNull();
  }

  @Test
  void backoffDoublesUpToTheMaximum() {
    assertThat(List.of(1, 2, 3, 4, 10).stream().map(feeds::backoff))
        .containsExactly(
            Duration.ofMinutes(1),
            Duration.ofMinutes(2),
            Duration.ofMinutes(4),
            Duration.ofMinutes(5),
            Duration.ofMinutes(5));
  }

  private static void serve(FeedKind kind) {
    renfe.stubFor(
        get("/" + kind.path())
            .willReturn(
                aResponse()
                    .withHeader("ETag", etag(kind))
                    .withHeader("Cache-Control", "max-age=30")
                    .withBody(Fixtures.bytes(kind))));
  }

  private static String etag(FeedKind kind) {
    return "\"" + kind.name() + "\"";
  }

  private static int requests(FeedKind kind) {
    return renfe.findAll(getRequestedFor(urlEqualTo("/" + kind.path()))).size();
  }

  /** A clock the test moves by hand. */
  static final class MutableClock extends Clock {
    private Instant now;

    MutableClock(Instant start) {
      this.now = start;
    }

    void advance(Duration duration) {
      now = now.plus(duration);
    }

    @Override
    public Instant instant() {
      return now;
    }

    @Override
    public ZoneId getZone() {
      return ZoneId.of("Europe/Madrid");
    }

    @Override
    public Clock withZone(ZoneId zone) {
      throw new UnsupportedOperationException();
    }
  }
}
