package dev.anden.punctuality;

import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.core.namedparam.SqlParameterSource;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Writes observations into the day partitions of {@code punctuality_observation}. */
@Repository
class ObservationStore {

  private static final DateTimeFormatter PARTITION_SUFFIX = DateTimeFormatter.BASIC_ISO_DATE;

  private static final String UPSERT =
      """
      INSERT INTO punctuality_observation AS o
        (service_date, trip_id, stop_sequence, stop_id, nucleo_id, route_id, line,
         scheduled_at, delay_secs, evidence, observed_at)
      VALUES (:serviceDate, :tripId, :stopSequence, :stopId, :nucleoId, :routeId, :line,
              :scheduledAt, :delay, :evidence, :observedAt)
      ON CONFLICT (service_date, trip_id, stop_sequence) DO UPDATE
        SET stop_id = excluded.stop_id,
            scheduled_at = excluded.scheduled_at,
            delay_secs = excluded.delay_secs,
            evidence = excluded.evidence,
            observed_at = excluded.observed_at
        WHERE excluded.evidence > o.evidence
      """;

  private final JdbcClient jdbc;
  private final NamedParameterJdbcTemplate batch;
  private final Set<LocalDate> partitions = ConcurrentHashMap.newKeySet();

  ObservationStore(JdbcClient jdbc, NamedParameterJdbcTemplate batch) {
    this.jdbc = jdbc;
    this.batch = batch;
  }

  /**
   * Inserts new observations and upgrades the ones whose evidence improves; the rest are left as
   * they are, so writing the same snapshot twice changes nothing.
   *
   * @return rows inserted or changed
   */
  int upsert(Collection<Observation> observations) {
    if (observations.isEmpty()) {
      return 0;
    }
    observations.stream().map(Observation::serviceDate).distinct().forEach(this::ensurePartition);
    SqlParameterSource[] rows =
        observations.stream().map(ObservationStore::parameters).toArray(SqlParameterSource[]::new);
    int changed = 0;
    for (int count : batch.batchUpdate(UPSERT, rows)) {
      changed += Math.max(count, 0);
    }
    return changed;
  }

  /** Creates the partition of a service date if it does not exist yet. */
  void ensurePartition(LocalDate day) {
    if (partitions.contains(day)) {
      return;
    }
    // Dates are formatted by us, never taken from input: safe to put in the DDL.
    jdbc.sql(
            "CREATE TABLE IF NOT EXISTS punctuality_observation_%s PARTITION OF punctuality_observation FOR VALUES FROM ('%s') TO ('%s')"
                .formatted(day.format(PARTITION_SUFFIX), day, day.plusDays(1)))
        .update();
    partitions.add(day);
  }

  /** Drops the partition of a service date, with all its observations. */
  void dropPartition(LocalDate day) {
    partitions.remove(day);
    jdbc.sql(
            "DROP TABLE IF EXISTS punctuality_observation_%s"
                .formatted(day.format(PARTITION_SUFFIX)))
        .update();
  }

  /** Partitions that exist, oldest first. */
  List<LocalDate> partitions() {
    return jdbc.sql(
            """
            SELECT to_date(right(c.relname, 8), 'YYYYMMDD')
            FROM pg_inherits i
            JOIN pg_class c ON c.oid = i.inhrelid
            WHERE i.inhparent = 'punctuality_observation'::regclass
            ORDER BY 1
            """)
        .query(LocalDate.class)
        .list();
  }

  private static SqlParameterSource parameters(Observation o) {
    return new MapSqlParameterSource()
        .addValue("serviceDate", o.serviceDate())
        .addValue("tripId", o.tripId())
        .addValue("stopSequence", o.stopSequence())
        .addValue("stopId", o.stopId())
        .addValue("nucleoId", o.nucleoId())
        .addValue("routeId", o.routeId())
        .addValue("line", o.line())
        .addValue("scheduledAt", Timestamp.from(o.scheduledAt()))
        .addValue("delay", o.delaySeconds())
        .addValue("evidence", o.evidence().code())
        .addValue("observedAt", Timestamp.from(o.observedAt()));
  }
}
