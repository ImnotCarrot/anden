package dev.anden.gtfs.realtime;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.absent;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import com.github.tomakehurst.wiremock.http.Fault;
import com.github.tomakehurst.wiremock.junit5.WireMockExtension;
import dev.anden.config.AndenProperties;
import dev.anden.gtfs.realtime.RealtimeFeedClient.FetchResult;
import java.net.URI;
import java.time.Duration;
import java.time.ZoneId;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

class RealtimeFeedClientTest {

  private static final String ETAG = "\"6b16e6f1-88e1\"";

  @RegisterExtension
  static WireMockExtension renfe =
      WireMockExtension.newInstance().options(wireMockConfig().dynamicPort()).build();

  static final AndenProperties ANDEN =
      new AndenProperties(ZoneId.of("Europe/Madrid"), null, "anden-test");

  static RealtimeProperties properties(String baseUrl) {
    return new RealtimeProperties(
        URI.create(baseUrl + "/"),
        false,
        Duration.ofSeconds(30),
        Duration.ofMinutes(5),
        Duration.ofSeconds(2),
        Duration.ofMinutes(5));
  }

  private final RealtimeFeedClient client =
      new RealtimeFeedClient(properties(renfe.baseUrl()), ANDEN);

  @Test
  void downloadsAndParsesTheFeed() {
    renfe.stubFor(
        get("/vehicle_positions.pb")
            .withHeader("If-None-Match", absent())
            .willReturn(
                aResponse()
                    .withHeader("ETag", ETAG)
                    .withHeader("Cache-Control", "public")
                    .withHeader("Cache-Control", "max-age=30")
                    .withBody(Fixtures.bytes(FeedKind.VEHICLE_POSITIONS))));

    FetchResult result = client.fetch(FeedKind.VEHICLE_POSITIONS, null);

    assertThat(result)
        .isInstanceOfSatisfying(
            FetchResult.Modified.class,
            modified -> {
              assertThat(modified.etag()).isEqualTo(ETAG);
              assertThat(modified.maxAge()).contains(Duration.ofSeconds(30));
              assertThat(FeedMapper.feedTimestamp(modified.message()))
                  .isEqualTo(Fixtures.VEHICLES_AT);
            });
    renfe.verify(
        getRequestedFor(urlEqualTo("/vehicle_positions.pb"))
            .withHeader("User-Agent", equalTo("anden-test")));
  }

  @Test
  void sendsTheEtagAndAcceptsNotModified() {
    renfe.stubFor(
        get("/alerts.pb")
            .withHeader("If-None-Match", equalTo(ETAG))
            .willReturn(aResponse().withStatus(304).withHeader("Cache-Control", "max-age=30")));

    FetchResult result = client.fetch(FeedKind.ALERTS, ETAG);

    assertThat(result)
        .isEqualTo(new FetchResult.NotModified(java.util.Optional.of(Duration.ofSeconds(30))));
  }

  @Test
  void failsOnServerErrors() {
    renfe.stubFor(get("/trip_updates.pb").willReturn(aResponse().withStatus(503)));

    assertThatExceptionOfType(RealtimeFetchException.class)
        .isThrownBy(() -> client.fetch(FeedKind.TRIP_UPDATES, null))
        .withMessageContaining("503");
  }

  @Test
  void failsOnBrokenConnections() {
    renfe.stubFor(
        get("/trip_updates.pb").willReturn(aResponse().withFault(Fault.CONNECTION_RESET_BY_PEER)));

    assertThatExceptionOfType(RealtimeFetchException.class)
        .isThrownBy(() -> client.fetch(FeedKind.TRIP_UPDATES, null));
  }

  @Test
  void failsOnTimeouts() {
    renfe.stubFor(
        get("/trip_updates.pb")
            .willReturn(
                aResponse().withFixedDelay(3_000).withBody(Fixtures.bytes(FeedKind.TRIP_UPDATES))));

    assertThatExceptionOfType(RealtimeFetchException.class)
        .isThrownBy(() -> client.fetch(FeedKind.TRIP_UPDATES, null));
  }

  @Test
  void rejectsBodiesThatAreNotGtfsRealtime() {
    // e.g. an HTML error page from a firewall or proxy instead of the feed.
    renfe.stubFor(
        get("/alerts.pb")
            .willReturn(aResponse().withBody("<html><body>Request Rejected</body></html>")));

    assertThatExceptionOfType(RealtimeFormatException.class)
        .isThrownBy(() -> client.fetch(FeedKind.ALERTS, null));
  }
}
