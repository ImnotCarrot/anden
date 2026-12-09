package dev.anden.gtfs.statics;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;

import dev.anden.TestcontainersConfiguration;
import io.micrometer.core.instrument.MeterRegistry;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

/** Imports the real-data mini fixture into PostgreSQL (Testcontainers). */
@SpringBootTest
@Import({TestcontainersConfiguration.class, GtfsScheduleImporterIT.FixedClock.class})
class GtfsScheduleImporterIT {

  private static final ZoneId MADRID = ZoneId.of("Europe/Madrid");
  private static final LocalDate TODAY = LocalDate.of(2026, 12, 8);
  private static final ScheduleWindow WINDOW = ScheduleWindow.around(TODAY);

  @TestConfiguration(proxyBeanMethods = false)
  static class FixedClock {
    @Bean
    @Primary
    Clock fixedClock() {
      return Clock.fixed(TODAY.atTime(10, 0).atZone(MADRID).toInstant(), MADRID);
    }
  }

  @Autowired GtfsScheduleImporter importer;
  @Autowired ScheduleRefresher refresher;
  @Autowired JdbcClient jdbc;
  @Autowired MeterRegistry meters;
  @MockitoBean GtfsFeedClient client;

  @TempDir Path tmp;
  private GtfsFeed feed;

  @BeforeEach
  void setUp() {
    jdbc.sql("TRUNCATE route, stop, trip, stop_time, stop_nucleo, feed_import").update();
    feed =
        new GtfsFeed(
            GtfsFixtures.zip("murcia-mini", tmp),
            "https://example.test/gtfs.zip",
            "\"v1\"",
            Instant.parse("2026-12-07T03:08:40Z"),
            true);
  }

  @Test
  void keepsOnlyTripsOfYesterdayTodayAndTomorrow() {
    ImportResult result = importer.importFeed(feed, WINDOW);

    assertThat(result).isEqualTo(new ImportResult(WINDOW, 2, 21, 5, 55, 2));
    assertThat(
            jdbc.sql("SELECT trip_id || '@' || service_date FROM trip ORDER BY 1")
                .query(String.class)
                .list())
        .containsExactly(
            "4140L24700C1@2026-12-07",
            "4140L84929C2@2026-12-07",
            "4141M84929C2@2026-12-08",
            "4142X24700C1@2026-12-09",
            "4142X84929C2@2026-12-09");
  }

  @Test
  void keepsTheThinnedShapesOfTheWindowsTrips() {
    importer.importFeed(feed, WINDOW);

    // The fixture has 41_C1 and 41_C2 (2 147 and 2 237 points) and their _INV twins, which no
    // trip of the window uses.
    record Shape(String id, int points, int lastSeq, double firstLat, double lastLon) {}
    List<Shape> shapes =
        jdbc.sql(
                """
                SELECT shape_id, count(*), max(seq),
                       (array_agg(lat ORDER BY seq))[1], (array_agg(lon ORDER BY seq DESC))[1]
                FROM shape_point GROUP BY shape_id ORDER BY shape_id
                """)
            .query((rs, n) ->
                new Shape(
                    rs.getString(1), rs.getInt(2), rs.getInt(3), rs.getDouble(4), rs.getDouble(5)))
            .list();

    assertThat(shapes).extracting(Shape::id).containsExactly("41_C1", "41_C2");
    assertThat(shapes)
        .allSatisfy(shape -> {
          assertThat(shape.points()).isBetween(10, 500);
          assertThat(shape.lastSeq()).isEqualTo(shape.points() - 1);
        });
    // The ends are kept as they are in shapes.txt.
    assertThat(shapes.getFirst().firstLat()).isEqualTo(37.9746865);
    assertThat(shapes.getFirst().lastLon()).isEqualTo(-0.495765);
  }

  @Test
  void stripsRenfePadding() {
    importer.importFeed(feed, WINDOW);

    assertThat(
            jdbc.sql(
                    "SELECT route_id || '|' || nucleo_id || '|' || short_name || '|' || long_name"
                        + " FROM route ORDER BY route_id")
                .query(String.class)
                .list())
        .containsExactly(
            "41T0001C1|41|C1|Murcia del Carmen - Alacant Terminal",
            "41T0027C2|41|C2|Murcia del Carmen - Aguilas");
    assertThat(
            jdbc.sql("SELECT count(*) FROM trip WHERE headsign IS NOT NULL")
                .query(Integer.class)
                .single())
        .isZero();
  }

  @Test
  void resolvesTimesPastMidnightToTheNextCalendarDay() {
    importer.importFeed(feed, WINDOW);

    OffsetDateTime arrival =
        jdbc.sql(
                """
                SELECT arrival_at FROM stop_time
                WHERE trip_id = '4140L84929C2' AND service_date = '2026-12-07'
                  AND stop_sequence = 11
                """)
            .query(OffsetDateTime.class)
            .single();
    int seconds =
        jdbc.sql(
                """
                SELECT arrival_secs FROM stop_time
                WHERE trip_id = '4140L84929C2' AND service_date = '2026-12-07'
                  AND stop_sequence = 11
                """)
            .query(Integer.class)
            .single();

    assertThat(seconds).isEqualTo(24 * 3600 + 60);
    assertThat(arrival.atZoneSameInstant(MADRID).toLocalDateTime())
        .isEqualTo(LocalDate.of(2026, 12, 8).atTime(0, 1));
  }

  @Test
  void derivesTheNucleosOfEachStop() {
    importer.importFeed(feed, WINDOW);

    assertThat(jdbc.sql("SELECT DISTINCT nucleo_id FROM stop_nucleo").query(String.class).list())
        .containsExactly("41");
    assertThat(jdbc.sql("SELECT count(*) FROM stop_nucleo").query(Integer.class).single())
        .isEqualTo(21);
  }

  @Test
  void importingTwiceDoesNotDuplicateRows() {
    importer.importFeed(feed, WINDOW);
    importer.importFeed(feed, WINDOW);

    for (String table : List.of("route", "stop", "trip", "stop_time", "stop_nucleo")) {
      Integer staged = jdbc.sql("SELECT count(*) FROM " + table).query(Integer.class).single();
      assertThat(staged).as(table).isEqualTo(expectedRows(table));
    }
    assertThat(jdbc.sql("SELECT count(*) FROM stop_time_staging").query(Integer.class).single())
        .isZero();
    assertThat(jdbc.sql("SELECT count(*) FROM feed_import").query(Integer.class).single())
        .isEqualTo(2);
  }

  @Test
  void recordsTheProvenanceOfTheImport() {
    importer.importFeed(feed, WINDOW);

    var row =
        jdbc.sql(
                "SELECT etag, last_modified, window_start, window_end, stop_times FROM feed_import")
            .query((rs, n) ->
                List.of(
                    rs.getString(1),
                    rs.getObject(2, OffsetDateTime.class).toInstant(),
                    rs.getObject(3, LocalDate.class),
                    rs.getObject(4, LocalDate.class),
                    rs.getInt(5)))
            .single();

    assertThat(row)
        .containsExactly(
            "\"v1\"",
            Instant.parse("2026-12-07T03:08:40Z"),
            LocalDate.of(2026, 12, 7),
            LocalDate.of(2026, 12, 9),
            55);
  }

  @Test
  void refresherSkipsAFeedAlreadyLoadedForTheSameWindow() {
    given(client.fetch()).willReturn(feed);

    assertThat(refresher.refresh()).isPresent();
    assertThat(refresher.refresh()).isEmpty();

    given(client.fetch())
        .willReturn(
            new GtfsFeed(feed.zip(), feed.sourceUrl(), "\"v2\"", feed.lastModified(), true));
    assertThat(refresher.refresh()).isPresent();
    assertThat(jdbc.sql("SELECT count(*) FROM feed_import").query(Integer.class).single())
        .isEqualTo(2);
  }

  @Test
  void refresherCountsImportsAndFailures() {
    long imports = meters.get("anden.gtfs.import").timer().count();
    double failures = meters.get("anden.gtfs.import.failures").counter().count();
    given(client.fetch()).willReturn(feed);
    refresher.refresh();

    given(client.fetch()).willThrow(new IllegalStateException("Renfe is down"));
    assertThatThrownBy(refresher::refresh).hasMessage("Renfe is down");

    assertThat(meters.get("anden.gtfs.import").timer().count()).isEqualTo(imports + 1);
    assertThat(meters.get("anden.gtfs.import.failures").counter().count()).isEqualTo(failures + 1);
  }

  private static int expectedRows(String table) {
    return switch (table) {
      case "route" -> 2;
      case "stop" -> 21;
      case "trip" -> 5;
      case "stop_time" -> 55;
      case "stop_nucleo" -> 21;
      default -> throw new IllegalArgumentException(table);
    };
  }
}
