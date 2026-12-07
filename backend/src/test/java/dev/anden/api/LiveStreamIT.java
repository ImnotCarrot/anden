package dev.anden.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import com.jayway.jsonpath.DocumentContext;
import com.jayway.jsonpath.JsonPath;
import dev.anden.TestcontainersConfiguration;
import dev.anden.gtfs.realtime.FeedKind;
import dev.anden.gtfs.realtime.FeedStatus;
import dev.anden.gtfs.realtime.RealtimeSnapshot;
import dev.anden.gtfs.realtime.RealtimeSnapshotUpdated;
import dev.anden.gtfs.realtime.TripUpdate;
import dev.anden.gtfs.realtime.VehiclePosition;
import dev.anden.gtfs.realtime.VehiclePosition.VehicleStatus;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;

/**
 * The whole live path over real HTTP: a realtime snapshot is joined with the schedule in PostgreSQL
 * and pushed to an SSE client.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfiguration.class)
class LiveStreamIT {

  private static final Instant T0 = Instant.parse("2026-12-08T21:10:00Z");
  private static final String C2 = "4141M84929C2";
  private static final String MADRID_TRIP = "1041M19799C1";

  @LocalServerPort int port;
  @Autowired JdbcClient jdbc;
  @Autowired ApplicationEventPublisher events;
  @Autowired LiveStreams streams;

  private final HttpClient http = HttpClient.newHttpClient();

  @BeforeEach
  void schedule() {
    jdbc.sql("TRUNCATE route, stop, trip, stop_time, stop_nucleo").update();
    jdbc.sql(
            """
            INSERT INTO route VALUES
              ('41T0027C2', '41', 'C2', 'Murcia del Carmen - Águilas', 2, 'E93CAC', 'FFFFFF');
            INSERT INTO stop VALUES
              ('06006', 'Lorca-Sutullena', 37.6721129, -1.6962305, 1),
              ('07004', 'Águilas', 37.4098650, -1.5725342, 2);
            INSERT INTO stop_nucleo VALUES ('06006', '41'), ('07004', '41');
            INSERT INTO trip (trip_id, service_date, route_id) VALUES
              ('4141M84929C2', '2026-12-08', '41T0027C2');
            INSERT INTO stop_time VALUES
              ('4141M84929C2', '2026-12-08', 5, '06006', 80220, 81000,
               '2026-12-08 22:17:00+01', '2026-12-08 22:30:00+01'),
              ('4141M84929C2', '2026-12-08', 11, '07004', 86460, 86460,
               '2026-12-09 00:01:00+01', '2026-12-09 00:01:00+01');
            """)
        .update();
  }

  @Test
  void sendsTheCurrentStateOnConnectAndEveryNewOne() throws Exception {
    publish(T0, null);

    try (SseClient client = connect("/api/live/stream?nucleo=41")) {
      DocumentContext first = client.next();
      assertThat(first.read("$.takenAt", String.class)).isEqualTo("2026-12-08T21:10:00Z");
      assertThat(first.read("$.nucleo", String.class)).isEqualTo("41");
      // Only the núcleo asked for: the Madrid train is filtered out.
      assertThat(first.read("$.trains[*].tripId", List.class)).containsExactly(C2);
      assertThat(first.read("$.trains[0].line.name", String.class)).isEqualTo("C2");
      assertThat(first.read("$.trains[0].line.color", String.class)).isEqualTo("#E93CAC");
      assertThat(first.read("$.trains[0].destination", String.class)).isEqualTo("Águilas");
      assertThat(first.read("$.trains[0].stop.name", String.class)).isEqualTo("Lorca-Sutullena");
      assertThat(first.read("$.trains[0].status", String.class)).isEqualTo("incoming");
      assertThat(first.read("$.trains[0].scheduledAt", String.class))
          .isEqualTo("2026-12-08T21:17:00Z");
      assertThat((Object) first.read("$.trains[0].delay")).isNull();

      publish(T0.plusSeconds(30), 420);

      DocumentContext second = client.next();
      assertThat(second.read("$.takenAt", String.class)).isEqualTo("2026-12-08T21:10:30Z");
      assertThat(second.read("$.trains[0].delay", Integer.class)).isEqualTo(420);
      assertThat(second.read("$.trains[0].expectedAt", String.class))
          .isEqualTo("2026-12-08T21:24:00Z");
    }
  }

  @Test
  void streamsAllOfSpainWithoutANucleo() throws Exception {
    publish(T0, null);

    try (SseClient client = connect("/api/live/stream")) {
      DocumentContext state = client.next();
      assertThat(state.read("$.nucleo", String.class)).isNull();
      // A train missing from the schedule keeps its núcleo, taken from its trip id.
      assertThat(state.read("$.trains[*].nucleo", List.class)).containsExactly("10", "41");
      assertThat((Object) state.read("$.trains[0].line")).isNull();
    }
  }

  @Test
  void forgetsClientsThatDisconnect() throws Exception {
    int before = streams.count();
    SseClient client = connect("/api/live/stream?nucleo=41");
    client.next();
    assertThat(streams.count()).isEqualTo(before + 1);

    client.close();

    await()
        .atMost(Duration.ofSeconds(10))
        .untilAsserted(() -> {
          streams.heartbeat();
          assertThat(streams.count()).isEqualTo(before);
        });
  }

  @Test
  void servesTheSameStateAsPlainJson() throws Exception {
    publish(T0, 420);

    HttpResponse<String> response = get("/api/live?nucleo=41");

    assertThat(response.statusCode()).isEqualTo(200);
    DocumentContext body = JsonPath.parse(response.body());
    assertThat(body.read("$.trains[0].tripId", String.class)).isEqualTo(C2);
    assertThat(body.read("$.trains[0].delay", Integer.class)).isEqualTo(420);
  }

  @Test
  void rejectsUnknownAndMalformedNucleos() throws Exception {
    assertThat(get("/api/live/stream?nucleo=99").statusCode()).isEqualTo(404);
    assertThat(get("/api/live/stream?nucleo=madrid").statusCode()).isEqualTo(400);
    assertThat(get("/api/live?nucleo=99").statusCode()).isEqualTo(404);
  }

  private void publish(Instant takenAt, Integer delay) {
    Map<FeedKind, FeedStatus> feeds = new EnumMap<>(FeedKind.class);
    for (FeedKind kind : FeedKind.values()) {
      feeds.put(kind, new FeedStatus(kind, takenAt, takenAt, takenAt, 0, null, 2));
    }
    List<VehiclePosition> vehicles =
        List.of(
            new VehiclePosition(
                C2, "84929", "C2-84929", 37.67, -1.69, VehicleStatus.INCOMING_AT, "06006", takenAt),
            new VehiclePosition(
                MADRID_TRIP,
                "19799",
                "C1-19799",
                40.4,
                -3.7,
                VehicleStatus.STOPPED_AT,
                "18000",
                takenAt));
    Map<String, TripUpdate> updates =
        delay == null ? Map.of() : Map.of(C2, new TripUpdate(C2, false, delay, List.of(), null));
    events.publishEvent(
        new RealtimeSnapshotUpdated(
            new RealtimeSnapshot(takenAt, feeds, vehicles, updates, List.of())));
  }

  private HttpResponse<String> get(String path) throws IOException, InterruptedException {
    return http.send(
        HttpRequest.newBuilder(uri(path)).timeout(Duration.ofSeconds(5)).build(),
        HttpResponse.BodyHandlers.ofString());
  }

  private URI uri(String path) {
    return URI.create("http://localhost:" + port + path);
  }

  private SseClient connect(String path) throws IOException, InterruptedException {
    HttpResponse<InputStream> response =
        http.send(
            HttpRequest.newBuilder(uri(path)).header("Accept", "text/event-stream").build(),
            HttpResponse.BodyHandlers.ofInputStream());
    assertThat(response.statusCode()).isEqualTo(200);
    assertThat(response.headers().firstValue("Content-Type"))
        .hasValueSatisfying(v -> assertThat(v).startsWith("text/event-stream"));
    return new SseClient(response.body());
  }

  /** Minimal SSE reader: collects the data of each {@code snapshot} event on a virtual thread. */
  private static final class SseClient implements AutoCloseable {
    private final InputStream body;
    private final BlockingQueue<String> snapshots = new LinkedBlockingQueue<>();

    SseClient(InputStream body) {
      this.body = body;
      Thread.ofVirtual().start(this::read);
    }

    private void read() {
      try (BufferedReader reader =
          new BufferedReader(new InputStreamReader(body, StandardCharsets.UTF_8))) {
        String event = null;
        StringBuilder data = new StringBuilder();
        for (String line; (line = reader.readLine()) != null; ) {
          if (line.startsWith("event:")) {
            event = line.substring(6).strip();
          } else if (line.startsWith("data:")) {
            data.append(line.substring(5));
          } else if (line.isEmpty()) {
            if (LiveStreams.EVENT.equals(event)) {
              snapshots.add(data.toString());
            }
            event = null;
            data.setLength(0);
          }
        }
      } catch (IOException e) {
        // Closed by the test.
      }
    }

    DocumentContext next() throws InterruptedException {
      String json = snapshots.poll(10, TimeUnit.SECONDS);
      assertThat(json).as("snapshot event within 10 s").isNotNull();
      return JsonPath.parse(json);
    }

    @Override
    public void close() throws IOException {
      body.close();
    }
  }
}
