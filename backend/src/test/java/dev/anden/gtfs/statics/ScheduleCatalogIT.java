package dev.anden.gtfs.statics;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import dev.anden.TestcontainersConfiguration;
import dev.anden.gtfs.statics.ScheduleCatalog.Nucleo;
import dev.anden.gtfs.statics.ScheduleCatalog.ScheduledDeparture;
import dev.anden.gtfs.statics.ScheduleCatalog.ScheduledStop;
import dev.anden.gtfs.statics.ScheduleCatalog.TripContext;
import dev.anden.gtfs.statics.ScheduleCatalog.TripStop;
import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

/** Catalog queries and the published API docs, against the imported mini fixture. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class ScheduleCatalogIT {

  @Autowired GtfsScheduleImporter importer;
  @Autowired ScheduleCatalog catalog;
  @Autowired JdbcClient jdbc;
  @Autowired MockMvcTester mvc;
  @TempDir Path tmp;

  @BeforeEach
  void importFixture() {
    jdbc.sql("TRUNCATE route, stop, trip, stop_time, shape_point, stop_nucleo, feed_import")
        .update();
    GtfsFeed feed =
        new GtfsFeed(
            GtfsFixtures.zip("murcia-mini", tmp), "https://example.test", null, null, true);
    importer.importFeed(feed, ScheduleWindow.around(LocalDate.of(2026, 12, 8)));
  }

  @Test
  void drawsOneShapePerLineAndDirectionPair() {
    // A return trip on the twin shape, which the fixture's window does not include.
    jdbc.sql(
            """
            INSERT INTO trip (trip_id, service_date, route_id, shape_id)
            VALUES ('return', '2026-12-08', '41T0001C1', '41_C1_INV');
            INSERT INTO shape_point VALUES ('41_C1_INV', 0, 38.3455318, -0.495765),
                                           ('41_C1_INV', 1, 37.9746865, -1.1310781);
            """)
        .update();

    List<ScheduleCatalog.Shape> shapes = catalog.shapes("41");

    assertThat(shapes)
        .extracting(
            ScheduleCatalog.Shape::id, ScheduleCatalog.Shape::line, ScheduleCatalog.Shape::color)
        .containsExactly(tuple("41_C1", "C1", "73B6E0"), tuple("41_C2", "C2", "E93CAC"));
    assertThat(shapes.getFirst().points().getFirst())
        .isEqualTo(new GeoPoint(37.9746865, -1.1310781));
    assertThat(catalog.shapes(null)).hasSize(2);
    assertThat(catalog.shapes("10")).isEmpty();
  }

  @Test
  void countsRoutesAndServedStopsPerNucleo() {
    assertThat(catalog.nucleos()).hasSize(15).contains(new Nucleo("41", "Murcia/Alicante", 2, 21));
    assertThat(catalog.nucleo("10")).contains(new Nucleo("10", "Madrid", 0, 0));
  }

  @Test
  void filtersRoutesAndStopsByNucleo() {
    assertThat(catalog.routes("41"))
        .extracting(ScheduleCatalog.Route::shortName)
        .containsExactly("C1", "C2");
    assertThat(catalog.routes("10")).isEmpty();
    assertThat(catalog.routes(null)).hasSize(2);

    assertThat(catalog.stops("41"))
        .hasSize(21)
        .first()
        .satisfies(s -> {
          // Accent-aware ordering: "Águilas" sorts before "Alacant Terminal".
          assertThat(s.name()).isEqualTo("Águilas");
          assertThat(s.nucleos()).containsExactly("41");
        });
    assertThat(catalog.stops("10")).isEmpty();
  }

  @Test
  void givesTheScheduleContextOfLiveTrains() {
    TripStop c2 = new TripStop("4141M84929C2", "06006");
    TripStop c2Unknown = new TripStop("4141M84929C2", "99999");
    TripStop c1NoStop = new TripStop("4142X24700C1", null);
    TripStop missing = new TripStop("1040L00000C1", "18000");

    var contexts =
        catalog.tripContexts(List.of(c2, c2Unknown, c1NoStop, missing), LocalDate.of(2026, 12, 8));

    assertThat(contexts).containsOnlyKeys(c2, c2Unknown, c1NoStop);
    assertThat(contexts.get(c2))
        .isEqualTo(
            new TripContext(
                LocalDate.of(2026, 12, 8),
                "41T0027C2",
                "41",
                "C2",
                "E93CAC",
                "FFFFFF",
                "Águilas",
                "Lorca-Sutullena",
                Instant.parse("2026-12-08T21:17:00Z"),
                Instant.parse("2026-12-08T21:30:00Z"),
                5));
    assertThat(contexts.get(c2Unknown).arrivalAt()).isNull();
    assertThat(contexts.get(c2Unknown).stopName()).isNull();
    assertThat(contexts.get(c2Unknown).stopSequence()).isNull();
    assertThat(contexts.get(c1NoStop).destination()).isNotBlank();
    assertThat(catalog.tripContexts(List.of(), LocalDate.of(2026, 12, 8))).isEmpty();
  }

  @Test
  void givesATripWithAllItsStops() {
    var trip = catalog.trip("4141M84929C2", LocalDate.of(2026, 12, 8)).orElseThrow();

    assertThat(trip.serviceDate()).isEqualTo(LocalDate.of(2026, 12, 8));
    assertThat(trip.line()).isEqualTo("C2");
    assertThat(trip.destination()).isEqualTo("Águilas");
    assertThat(trip.stops()).hasSize(11);
    assertThat(trip.stops().get(4))
        .isEqualTo(
            new ScheduledStop(
                5,
                "06006",
                "Lorca-Sutullena",
                Instant.parse("2026-12-08T21:17:00Z"),
                Instant.parse("2026-12-08T21:30:00Z")));
    // 24:01 on the 8th is 00:01 on the 9th.
    assertThat(trip.stops().getLast().arrivalAt()).isEqualTo(Instant.parse("2026-12-08T23:01:00Z"));
    assertThat(catalog.trip("1040L00000C1", LocalDate.of(2026, 12, 8))).isEmpty();
  }

  @Test
  void listsTheRoutesCallingAtAStop() {
    assertThat(catalog.routeIdsAt("06006")).containsExactly("41T0027C2");
    assertThat(catalog.routeIdsAt("99999")).isEmpty();
  }

  @Test
  void listsScheduledDeparturesWithoutTheLastStop() {
    var departures =
        catalog.departures(
            "06006", Instant.parse("2026-12-08T21:00:00Z"), Instant.parse("2026-12-09T22:00:00Z"));

    assertThat(departures)
        .extracting(ScheduledDeparture::tripId, ScheduledDeparture::departureAt)
        .containsExactly(
            tuple("4141M84929C2", Instant.parse("2026-12-08T21:30:00Z")),
            tuple("4142X84929C2", Instant.parse("2026-12-09T21:30:00Z")));
    assertThat(departures.getFirst())
        .satisfies(d -> {
          assertThat(d.sequence()).isEqualTo(5);
          assertThat(d.line()).isEqualTo("C2");
          assertThat(d.color()).isEqualTo("E93CAC");
          assertThat(d.destination()).isEqualTo("Águilas");
        });
    // Águilas is the terminus of the C2: nothing departs from there.
    assertThat(
            catalog.departures(
                "07004",
                Instant.parse("2026-12-07T00:00:00Z"),
                Instant.parse("2026-12-11T00:00:00Z")))
        .isEmpty();
  }

  @Test
  void findsAServedStop() {
    assertThat(catalog.stop("06006"))
        .hasValueSatisfying(s -> assertThat(s.name()).isEqualTo("Lorca-Sutullena"));
    assertThat(catalog.stop("99999")).isEmpty();
  }

  @Test
  void publishesTheOpenApiDocument() {
    var docs = assertThat(mvc.get().uri("/api/docs")).hasStatusOk().bodyJson();
    docs.extractingPath("$.info.title").isEqualTo("anden API");
    docs.extractingPath("$.paths")
        .asMap()
        .containsKeys(
            "/api/nucleos",
            "/api/routes",
            "/api/stops",
            "/api/live",
            "/api/live/stream",
            "/api/trips/{id}",
            "/api/stops/{id}/departures");
    assertThat(mvc.get().uri("/api/docs/ui"))
        .hasStatus3xxRedirection()
        .redirectedUrl()
        .endsWith("/swagger-ui/index.html");
  }
}
