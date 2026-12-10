package dev.anden.punctuality;

import dev.anden.config.AndenProperties;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Aggregates the observations of a service date into {@code punctuality_daily} and drops the detail
 * once it is old enough. Both are safe to repeat.
 */
@Service
class DailyAggregator {

  private static final Logger log = LoggerFactory.getLogger(DailyAggregator.class);

  /** Evidence code of a departure (see {@link Observation.Evidence}). */
  private static final short DEPARTED = Observation.Evidence.DEPARTED.code();

  private final JdbcClient jdbc;
  private final TransactionTemplate tx;
  private final ObservationStore store;
  private final String zone;

  DailyAggregator(
      JdbcClient jdbc, TransactionTemplate tx, ObservationStore store, AndenProperties anden) {
    this.jdbc = jdbc;
    this.tx = tx;
    this.store = store;
    this.zone = anden.zoneId().getId();
  }

  /** Days before {@code today} with observations that have not been aggregated yet. */
  List<LocalDate> pending(LocalDate today) {
    return store.partitions().stream()
        .filter(day -> day.isBefore(today))
        .filter(day -> totals(day).isEmpty())
        .toList();
  }

  /** Replaces the aggregates of a day with what its observations say now. */
  DayTotals aggregate(LocalDate day) {
    DayTotals totals =
        tx.execute(status -> {
          jdbc.sql("DELETE FROM punctuality_daily WHERE service_date = :day")
              .param("day", day)
              .update();
          boolean haveSchedule =
              jdbc.sql("SELECT EXISTS (SELECT 1 FROM trip WHERE service_date = :day)")
                  .param("day", day)
                  .query(Boolean.class)
                  .single();
          insertAggregates(day, haveSchedule);
          return recordDay(day, haveSchedule);
        });
    log.info(
        "Aggregated punctuality of {}: {} of {} departures seen ({} observations)",
        day,
        totals.observed(),
        totals.scheduled() == null ? "?" : totals.scheduled(),
        totals.observations());
    return totals;
  }

  /**
   * Drops the detail of the days before {@code today - retentionDays}, aggregating any of them that
   * was not aggregated yet.
   *
   * @return the days dropped
   */
  List<LocalDate> dropOlderThan(LocalDate today, int retentionDays) {
    LocalDate oldestKept = today.minusDays(retentionDays);
    List<LocalDate> old =
        store.partitions().stream().filter(day -> day.isBefore(oldestKept)).toList();
    for (LocalDate day : old) {
      if (totals(day).isEmpty()) {
        aggregate(day);
      }
      store.dropPartition(day);
      log.info("Dropped the punctuality detail of {}", day);
    }
    return old;
  }

  Optional<DayTotals> totals(LocalDate day) {
    return jdbc.sql(
            "SELECT observations, observed, scheduled FROM punctuality_day WHERE service_date = :day")
        .param("day", day)
        .query(DayTotals.class)
        .optional();
  }

  private void insertAggregates(LocalDate day, boolean haveSchedule) {
    jdbc.sql(
            """
            WITH obs AS (
              SELECT nucleo_id, line, stop_id,
                     CAST(extract(hour FROM scheduled_at AT TIME ZONE :zone) AS smallint) AS hour,
                     count(*) AS observed,
                     count(*) FILTER (WHERE delay_secs < 60) AS on_time,
                     count(*) FILTER (WHERE delay_secs >= 60 AND delay_secs < 300) AS late,
                     count(*) FILTER (WHERE delay_secs >= 300) AS very_late,
                     sum(delay_secs) AS delay_sum,
                     max(delay_secs) AS delay_max
              FROM punctuality_observation
              WHERE service_date = :day AND evidence = :departed
              GROUP BY 1, 2, 3, 4
            ), last_stop AS (
              SELECT trip_id, max(stop_sequence) AS stop_sequence
              FROM stop_time
              WHERE service_date = :day
              GROUP BY trip_id
            ), sched AS (
              -- Departures only: the last stop of a trip is an arrival. Road services
              -- (route_type 3) count too: some of them do send positions.
              SELECT r.nucleo_id, r.short_name AS line, st.stop_id,
                     CAST(extract(hour FROM st.departure_at AT TIME ZONE :zone) AS smallint) AS hour,
                     count(*) AS scheduled
              FROM stop_time st
              JOIN trip t ON t.trip_id = st.trip_id AND t.service_date = st.service_date
              JOIN route r ON r.route_id = t.route_id
              JOIN last_stop l ON l.trip_id = st.trip_id
              WHERE st.service_date = :day
                AND st.departure_at IS NOT NULL
                AND st.stop_sequence < l.stop_sequence
              GROUP BY 1, 2, 3, 4
            )
            INSERT INTO punctuality_daily
              (service_date, nucleo_id, line, stop_id, hour, scheduled, observed, on_time, late,
               very_late, delay_sum, delay_max)
            SELECT :day,
                   coalesce(o.nucleo_id, s.nucleo_id),
                   coalesce(o.line, s.line),
                   coalesce(o.stop_id, s.stop_id),
                   coalesce(o.hour, s.hour),
                   CASE WHEN :haveSchedule THEN coalesce(s.scheduled, 0) END,
                   coalesce(o.observed, 0),
                   coalesce(o.on_time, 0),
                   coalesce(o.late, 0),
                   coalesce(o.very_late, 0),
                   coalesce(o.delay_sum, 0),
                   o.delay_max
            FROM obs o
            FULL JOIN sched s
              ON s.nucleo_id = o.nucleo_id AND s.line = o.line
             AND s.stop_id = o.stop_id AND s.hour = o.hour
            """)
        .param("day", day)
        .param("zone", zone)
        .param("departed", DEPARTED)
        .param("haveSchedule", haveSchedule)
        .update();
  }

  private DayTotals recordDay(LocalDate day, boolean haveSchedule) {
    int observations =
        jdbc.sql("SELECT count(*) FROM punctuality_observation WHERE service_date = :day")
            .param("day", day)
            .query(Integer.class)
            .single();
    DayTotals totals =
        jdbc.sql(
                """
                SELECT :observations AS observations,
                       CAST(coalesce(sum(observed), 0) AS integer) AS observed,
                       CASE WHEN :haveSchedule
                            THEN CAST(coalesce(sum(scheduled), 0) AS integer) END AS scheduled
                FROM punctuality_daily WHERE service_date = :day
                """)
            .param("day", day)
            .param("observations", observations)
            .param("haveSchedule", haveSchedule)
            .query(DayTotals.class)
            .single();
    jdbc.sql(
            """
            INSERT INTO punctuality_day (service_date, aggregated_at, observations, observed, scheduled)
            VALUES (:day, now(), :observations, :observed, :scheduled)
            ON CONFLICT (service_date) DO UPDATE
              SET aggregated_at = excluded.aggregated_at,
                  observations = excluded.observations,
                  observed = excluded.observed,
                  scheduled = excluded.scheduled
            """)
        .param("day", day)
        .param("observations", totals.observations())
        .param("observed", totals.observed())
        .param("scheduled", totals.scheduled())
        .update();
    return totals;
  }

  /**
   * @param observations rows of detail, any evidence
   * @param observed departures seen
   * @param scheduled departures in the schedule; null if it was no longer loaded
   */
  record DayTotals(int observations, int observed, Integer scheduled) {}
}
