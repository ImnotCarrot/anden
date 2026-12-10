package dev.anden.gtfs.statics;

import java.nio.file.Path;
import java.time.LocalDate;
import org.springframework.boot.test.context.TestComponent;
import org.springframework.jdbc.core.simple.JdbcClient;

/** Loads a test schedule from other modules' tests, which cannot see the importer. */
@TestComponent
public class GtfsTestImports {

  private final GtfsScheduleImporter importer;
  private final JdbcClient jdbc;

  GtfsTestImports(GtfsScheduleImporter importer, JdbcClient jdbc) {
    this.importer = importer;
    this.jdbc = jdbc;
  }

  /** Replaces the schedule with the murcia-mini fixture, for the window around {@code today}. */
  public void importMurciaMini(LocalDate today, Path tmp) {
    jdbc.sql("TRUNCATE route, stop, trip, stop_time, shape_point, stop_nucleo, feed_import")
        .update();
    GtfsFeed feed =
        new GtfsFeed(
            GtfsFixtures.zip("murcia-mini", tmp), "https://example.test", null, null, true);
    importer.importFeed(feed, ScheduleWindow.around(today));
  }
}
