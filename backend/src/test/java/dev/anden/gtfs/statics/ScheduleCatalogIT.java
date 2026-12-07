package dev.anden.gtfs.statics;

import static org.assertj.core.api.Assertions.assertThat;

import dev.anden.TestcontainersConfiguration;
import dev.anden.gtfs.statics.ScheduleCatalog.Nucleo;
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
    jdbc.sql("TRUNCATE route, stop, trip, stop_time, stop_nucleo, feed_import").update();
    GtfsFeed feed =
        new GtfsFeed(
            GtfsFixtures.zip("murcia-mini", tmp), "https://example.test", null, null, true);
    importer.importFeed(feed, ScheduleWindow.around(LocalDate.of(2026, 12, 8)));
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
                Instant.parse("2026-12-08T21:30:00Z")));
    assertThat(contexts.get(c2Unknown).arrivalAt()).isNull();
    assertThat(contexts.get(c2Unknown).stopName()).isNull();
    assertThat(contexts.get(c1NoStop).destination()).isNotBlank();
    assertThat(catalog.tripContexts(List.of(), LocalDate.of(2026, 12, 8))).isEmpty();
  }

  @Test
  void publishesTheOpenApiDocument() {
    var docs = assertThat(mvc.get().uri("/api/docs")).hasStatusOk().bodyJson();
    docs.extractingPath("$.info.title").isEqualTo("anden API");
    docs.extractingPath("$.paths")
        .asMap()
        .containsKeys("/api/nucleos", "/api/routes", "/api/stops");
    assertThat(mvc.get().uri("/api/docs/ui"))
        .hasStatus3xxRedirection()
        .redirectedUrl()
        .endsWith("/swagger-ui/index.html");
  }
}
