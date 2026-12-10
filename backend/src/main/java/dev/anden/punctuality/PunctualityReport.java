package dev.anden.punctuality;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;

/**
 * Reads the aggregated punctuality ({@code punctuality_daily}) of a range of service dates: totals,
 * by line, by station, by weekday and hour, and day by day. Only days already aggregated count, so
 * today never shows up (D-028).
 */
@Service
public class PunctualityReport {

  /** The columns every grouping sums, in the order {@link Stats} reads them. */
  private static final String SUMS =
      """
      CAST(sum(p.scheduled) AS bigint) AS scheduled,
      CAST(coalesce(sum(p.observed), 0) AS bigint) AS observed,
      CAST(coalesce(sum(p.on_time), 0) AS bigint) AS on_time,
      CAST(coalesce(sum(p.late), 0) AS bigint) AS late,
      CAST(coalesce(sum(p.very_late), 0) AS bigint) AS very_late,
      CAST(coalesce(sum(p.delay_sum), 0) AS bigint) AS delay_sum,
      max(p.delay_max) AS delay_max
      """;

  private static final String FILTER =
      """
      p.service_date BETWEEN :from AND :to
      AND (CAST(:nucleo AS text) IS NULL OR p.nucleo_id = :nucleo)
      """;

  private final JdbcClient jdbc;

  PunctualityReport(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  /** First and last aggregated day, of any núcleo; empty before the first aggregation. */
  public Optional<Period> available() {
    return jdbc.sql(
            "SELECT min(service_date) AS first, max(service_date) AS last FROM punctuality_day")
        .query(Period.class)
        .optional()
        .filter(p -> p.first() != null);
  }

  /**
   * @param nucleoId null for every núcleo
   */
  public Report report(String nucleoId, LocalDate from, LocalDate to) {
    return new Report(
        aggregatedDays(from, to),
        summary(nucleoId, from, to),
        lines(nucleoId, from, to),
        stops(nucleoId, from, to),
        hours(nucleoId, from, to),
        days(nucleoId, from, to));
  }

  private int aggregatedDays(LocalDate from, LocalDate to) {
    return jdbc.sql("SELECT count(*) FROM punctuality_day WHERE service_date BETWEEN :from AND :to")
        .param("from", from)
        .param("to", to)
        .query(Integer.class)
        .single();
  }

  private Stats summary(String nucleoId, LocalDate from, LocalDate to) {
    return query("SELECT " + SUMS + " FROM punctuality_daily p WHERE " + FILTER, nucleoId, from, to)
        .query((rs, n) -> Stats.read(rs))
        .single();
  }

  private List<LineStats> lines(String nucleoId, LocalDate from, LocalDate to) {
    return query(
            """
            WITH colors AS (
              SELECT DISTINCT ON (nucleo_id, short_name) nucleo_id, short_name, color, text_color
              FROM route
              ORDER BY nucleo_id, short_name, route_id
            )
            SELECT p.nucleo_id, p.line, c.color, c.text_color, %s
            FROM punctuality_daily p
            LEFT JOIN colors c ON c.nucleo_id = p.nucleo_id AND c.short_name = p.line
            WHERE %s
            GROUP BY p.nucleo_id, p.line, c.color, c.text_color
            ORDER BY p.nucleo_id, length(p.line), p.line
            """
                .formatted(SUMS, FILTER),
            nucleoId,
            from,
            to)
        .query((rs, n) ->
            new LineStats(
                rs.getString("nucleo_id"),
                rs.getString("line"),
                rs.getString("color"),
                rs.getString("text_color"),
                Stats.read(rs)))
        .list();
  }

  private List<StopStats> stops(String nucleoId, LocalDate from, LocalDate to) {
    return query(
            """
            SELECT p.stop_id, s.name, %s
            FROM punctuality_daily p
            LEFT JOIN stop s ON s.stop_id = p.stop_id
            WHERE %s
            GROUP BY p.stop_id, s.name
            ORDER BY coalesce(s.name, p.stop_id), p.stop_id
            """
                .formatted(SUMS, FILTER),
            nucleoId,
            from,
            to)
        .query(
            (rs, n) -> new StopStats(rs.getString("stop_id"), rs.getString("name"), Stats.read(rs)))
        .list();
  }

  private List<HourStats> hours(String nucleoId, LocalDate from, LocalDate to) {
    return query(
            """
            SELECT CAST(extract(isodow FROM p.service_date) AS integer) AS weekday,
                   CAST(p.hour AS integer) AS hour, %s
            FROM punctuality_daily p
            WHERE %s
            GROUP BY 1, 2
            ORDER BY 1, 2
            """
                .formatted(SUMS, FILTER),
            nucleoId,
            from,
            to)
        .query((rs, n) -> new HourStats(rs.getInt("weekday"), rs.getInt("hour"), Stats.read(rs)))
        .list();
  }

  private List<DayStats> days(String nucleoId, LocalDate from, LocalDate to) {
    // Every aggregated day shows up, also those without a single departure of the núcleo.
    return query(
            """
            SELECT d.service_date,
                   CASE WHEN d.scheduled IS NOT NULL THEN coalesce(t.scheduled, 0) END AS scheduled,
                   coalesce(t.observed, 0) AS observed, coalesce(t.on_time, 0) AS on_time,
                   coalesce(t.late, 0) AS late, coalesce(t.very_late, 0) AS very_late,
                   coalesce(t.delay_sum, 0) AS delay_sum, t.delay_max
            FROM punctuality_day d
            LEFT JOIN (
              SELECT p.service_date, %s
              FROM punctuality_daily p
              WHERE %s
              GROUP BY p.service_date
            ) t ON t.service_date = d.service_date
            WHERE d.service_date BETWEEN :from AND :to
            ORDER BY d.service_date
            """
                .formatted(SUMS, FILTER),
            nucleoId,
            from,
            to)
        .query(
            (rs, n) -> new DayStats(rs.getObject("service_date", LocalDate.class), Stats.read(rs)))
        .list();
  }

  private JdbcClient.StatementSpec query(
      String sql, String nucleoId, LocalDate from, LocalDate to) {
    return jdbc.sql(sql).param("nucleo", nucleoId).param("from", from).param("to", to);
  }

  /**
   * @param aggregatedDays days of the range already aggregated
   */
  public record Report(
      int aggregatedDays,
      Stats summary,
      List<LineStats> lines,
      List<StopStats> stops,
      List<HourStats> hours,
      List<DayStats> days) {}

  public record Period(LocalDate first, LocalDate last) {}

  /**
   * @param color hex without '#'; null if the line is no longer in the schedule
   */
  public record LineStats(
      String nucleoId, String line, String color, String textColor, Stats stats) {}

  /**
   * @param name null if the stop is no longer in the schedule
   */
  public record StopStats(String stopId, String name, Stats stats) {}

  /**
   * @param weekday ISO day of the week of the service date, 1 (Monday) to 7 (Sunday)
   * @param hour hour of the scheduled departure, in Madrid time
   */
  public record HourStats(int weekday, int hour, Stats stats) {}

  public record DayStats(LocalDate date, Stats stats) {}

  /**
   * Departures of a group, summed over its rows.
   *
   * @param scheduled departures in the schedule; null if no day of the group had it loaded
   * @param observed departures seen, of which on time (under 1 min, early included), late (1 to 5
   *     min) and very late (5 min or more)
   * @param delaySum sum of the delays seen, in seconds
   * @param maxDelay largest delay seen, in seconds; null if none was seen
   */
  public record Stats(
      Long scheduled,
      long observed,
      long onTime,
      long late,
      long veryLate,
      long delaySum,
      Integer maxDelay) {

    static Stats read(java.sql.ResultSet rs) throws java.sql.SQLException {
      return new Stats(
          rs.getObject("scheduled", Long.class),
          rs.getLong("observed"),
          rs.getLong("on_time"),
          rs.getLong("late"),
          rs.getLong("very_late"),
          rs.getLong("delay_sum"),
          rs.getObject("delay_max", Integer.class));
    }

    /** Mean delay in seconds; null if nothing was seen. */
    public Double meanDelay() {
      return observed == 0 ? null : (double) delaySum / observed;
    }
  }
}
