package dev.anden.gtfs.statics;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.zip.ZipFile;
import javax.sql.DataSource;
import org.postgresql.PGConnection;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Loads one GTFS zip into the schedule tables, keeping only the trips of a {@link ScheduleWindow}.
 *
 * <p>Rows are streamed from the zip into unlogged staging tables with {@code COPY}, then copied
 * into the live tables in a single transaction: readers see either the previous schedule or the new
 * one, never a half-loaded state, and importing the same feed twice yields the same rows.
 */
@Component
class GtfsScheduleImporter {

  private static final Logger log = LoggerFactory.getLogger(GtfsScheduleImporter.class);
  private static final List<String> TABLES = List.of("route", "stop", "trip", "stop_time");

  private final DataSource dataSource;
  private final JdbcClient jdbc;
  private final TransactionTemplate transaction;
  private final Clock clock;
  private final ZoneId zone;

  GtfsScheduleImporter(
      DataSource dataSource, JdbcClient jdbc, TransactionTemplate transaction, Clock clock) {
    this.dataSource = dataSource;
    this.jdbc = jdbc;
    this.transaction = transaction;
    this.clock = clock;
    this.zone = clock.getZone();
  }

  ImportResult importFeed(GtfsFeed feed, ScheduleWindow window) {
    Instant started = clock.instant();
    truncateStaging();
    ImportResult result;
    try (ZipFile zip = new ZipFile(feed.zip().toFile())) {
      ServiceCalendar calendar = ServiceCalendar.read(zip, window);
      result = loadStaging(zip, calendar, window);
    } catch (IOException e) {
      throw new UncheckedIOException("Cannot open " + feed.zip(), e);
    } catch (SQLException e) {
      throw new IllegalStateException("COPY into staging tables failed", e);
    }
    transaction.executeWithoutResult(status -> swap(feed, result, started));
    truncateStaging();
    log.info(
        "Imported GTFS {}..{}: {} routes, {} stops, {} trips, {} stop times",
        window.start(),
        window.end(),
        result.routes(),
        result.stops(),
        result.trips(),
        result.stopTimes());
    return result;
  }

  private ImportResult loadStaging(ZipFile zip, ServiceCalendar calendar, ScheduleWindow window)
      throws SQLException {
    try (Connection connection = dataSource.getConnection()) {
      PGConnection pg = connection.unwrap(PGConnection.class);

      int routes;
      try (CopyWriter out =
          new CopyWriter(
              pg,
              "route_staging",
              "route_id, nucleo_id, short_name, long_name, route_type, color, text_color")) {
        GtfsTable.forEach(
            zip,
            "routes.txt",
            row -> {
              String routeId = row.required("route_id");
              out.row(
                  routeId,
                  Nucleos.fromRouteId(routeId),
                  row.required("route_short_name"),
                  Nucleos.routeLongName(row.raw("route_long_name")),
                  row.required("route_type"),
                  row.get("route_color"),
                  row.get("route_text_color"));
            });
        routes = out.rows();
      }

      int stops;
      try (CopyWriter out =
          new CopyWriter(pg, "stop_staging", "stop_id, name, lat, lon, wheelchair_boarding")) {
        GtfsTable.forEach(
            zip,
            "stops.txt",
            row ->
                out.row(
                    row.required("stop_id"),
                    row.required("stop_name"),
                    row.required("stop_lat"),
                    row.required("stop_lon"),
                    row.get("wheelchair_boarding")));
        stops = out.rows();
      }

      // trip_id -> service dates in the window; trips outside it are skipped entirely.
      Map<String, Set<LocalDate>> tripDates = new HashMap<>();
      int trips;
      try (CopyWriter out =
          new CopyWriter(
              pg,
              "trip_staging",
              "trip_id, service_date, route_id, headsign, wheelchair_accessible, block_id,"
                  + " shape_id")) {
        GtfsTable.forEach(
            zip,
            "trips.txt",
            row -> {
              Set<LocalDate> dates = calendar.datesOf(row.required("service_id"));
              if (dates.isEmpty()) {
                return;
              }
              String tripId = row.required("trip_id");
              tripDates.put(tripId, dates);
              for (LocalDate date : dates) {
                out.row(
                    tripId,
                    date,
                    row.required("route_id"),
                    row.get("trip_headsign"),
                    row.get("wheelchair_accessible"),
                    row.get("block_id"),
                    row.get("shape_id"));
              }
            });
        trips = out.rows();
      }

      int stopTimes;
      try (CopyWriter out =
          new CopyWriter(
              pg,
              "stop_time_staging",
              "trip_id, service_date, stop_sequence, stop_id, arrival_secs, departure_secs,"
                  + " arrival_at, departure_at")) {
        GtfsTable.forEach(
            zip,
            "stop_times.txt",
            row -> {
              Set<LocalDate> dates = tripDates.get(row.required("trip_id"));
              if (dates == null) {
                return;
              }
              GtfsTime arrival = parseTime(row, "arrival_time");
              GtfsTime departure = parseTime(row, "departure_time");
              int sequence = Integer.parseInt(row.required("stop_sequence"));
              for (LocalDate date : dates) {
                out.row(
                    row.required("trip_id"),
                    date,
                    sequence,
                    row.required("stop_id"),
                    arrival == null ? null : arrival.seconds(),
                    departure == null ? null : departure.seconds(),
                    arrival == null ? null : arrival.on(date, zone),
                    departure == null ? null : departure.on(date, zone));
              }
            });
        stopTimes = out.rows();
      }
      return new ImportResult(window, routes, stops, trips, stopTimes);
    }
  }

  private void swap(GtfsFeed feed, ImportResult result, Instant started) {
    jdbc.sql("TRUNCATE route, stop, trip, stop_time, stop_nucleo").update();
    for (String table : TABLES) {
      jdbc.sql("INSERT INTO " + table + " SELECT * FROM " + table + "_staging").update();
    }
    jdbc.sql(
            """
            INSERT INTO stop_nucleo (stop_id, nucleo_id)
            SELECT DISTINCT st.stop_id, r.nucleo_id
            FROM stop_time st
            JOIN trip t USING (trip_id, service_date)
            JOIN route r USING (route_id)
            """)
        .update();
    jdbc.sql(
            """
            INSERT INTO feed_import (source_url, etag, last_modified, window_start, window_end,
                                     routes, stops, trips, stop_times, started_at, finished_at)
            VALUES (:url, :etag, :lastModified, :start, :end,
                    :routes, :stops, :trips, :stopTimes, :startedAt, :finishedAt)
            """)
        .param("url", feed.sourceUrl())
        .param("etag", feed.etag())
        .param("lastModified", timestamp(feed.lastModified()))
        .param("start", result.window().start())
        .param("end", result.window().end())
        .param("routes", result.routes())
        .param("stops", result.stops())
        .param("trips", result.trips())
        .param("stopTimes", result.stopTimes())
        .param("startedAt", timestamp(started))
        .param("finishedAt", timestamp(clock.instant()))
        .update();
  }

  private void truncateStaging() {
    jdbc.sql("TRUNCATE route_staging, stop_staging, trip_staging, stop_time_staging").update();
  }

  private static GtfsTime parseTime(GtfsTable.Row row, String column) {
    try {
      return GtfsTime.parse(row.get(column));
    } catch (IllegalArgumentException e) {
      throw new GtfsFormatException(row.location() + ": " + e.getMessage(), e);
    }
  }

  private static java.time.OffsetDateTime timestamp(Instant instant) {
    return instant == null ? null : instant.atOffset(java.time.ZoneOffset.UTC);
  }
}
