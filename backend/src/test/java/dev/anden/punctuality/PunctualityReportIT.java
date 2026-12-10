package dev.anden.punctuality;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import dev.anden.TestcontainersConfiguration;
import dev.anden.gtfs.statics.GtfsTestImports;
import dev.anden.punctuality.PunctualityReport.DayStats;
import dev.anden.punctuality.PunctualityReport.HourStats;
import dev.anden.punctuality.PunctualityReport.LineStats;
import dev.anden.punctuality.PunctualityReport.Period;
import dev.anden.punctuality.PunctualityReport.Report;
import dev.anden.punctuality.PunctualityReport.Stats;
import dev.anden.punctuality.PunctualityReport.StopStats;
import java.nio.file.Path;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;

/**
 * The report over aggregates written by hand, with the murcia-mini schedule loaded for the names
 * and colours. 7 December 2026 is a Monday.
 */
@SpringBootTest
@Import({TestcontainersConfiguration.class, GtfsTestImports.class})
class PunctualityReportIT {

  static final LocalDate MONDAY = LocalDate.of(2026, 12, 7);
  static final LocalDate TUESDAY = MONDAY.plusDays(1);
  static final LocalDate WEDNESDAY = MONDAY.plusDays(2);

  @Autowired PunctualityReport report;
  @Autowired GtfsTestImports imports;
  @Autowired JdbcClient jdbc;
  @TempDir Path tmp;

  @BeforeEach
  void setUp() {
    jdbc.sql("TRUNCATE punctuality_daily, punctuality_day").update();
    imports.importMurciaMini(TUESDAY, tmp);
  }

  void day(LocalDate date, Integer scheduled) {
    jdbc.sql(
            """
            INSERT INTO punctuality_day (service_date, aggregated_at, observations, observed, scheduled)
            VALUES (:date, now(), 0, 0, :scheduled)
            """)
        .param("date", date)
        .param("scheduled", scheduled)
        .update();
  }

  /** One row of punctuality_daily, with every departure seen at the same delay. */
  void row(
      LocalDate date,
      String nucleo,
      String line,
      String stop,
      int hour,
      Integer scheduled,
      int observed,
      int delay) {
    jdbc.sql(
            """
            INSERT INTO punctuality_daily
              (service_date, nucleo_id, line, stop_id, hour, scheduled, observed, on_time, late,
               very_late, delay_sum, delay_max)
            VALUES (:date, :nucleo, :line, :stop, :hour, :scheduled, :observed,
                    CASE WHEN :delay < 60 THEN :observed ELSE 0 END,
                    CASE WHEN :delay >= 60 AND :delay < 300 THEN :observed ELSE 0 END,
                    CASE WHEN :delay >= 300 THEN :observed ELSE 0 END,
                    :observed * :delay, CASE WHEN :observed > 0 THEN :delay END)
            """)
        .param("date", date)
        .param("nucleo", nucleo)
        .param("line", line)
        .param("stop", stop)
        .param("hour", hour)
        .param("scheduled", scheduled)
        .param("observed", observed)
        .param("delay", delay)
        .update();
  }

  @Test
  void sumsTheRangeByLineStationHourAndDay() {
    day(MONDAY, 100);
    day(TUESDAY, 100);
    row(MONDAY, "41", "C1", "06005", 7, 4, 2, 0);
    row(MONDAY, "41", "C2", "06005", 7, 2, 1, 120);
    row(TUESDAY, "41", "C2", "06006", 8, 3, 3, 400);
    row(TUESDAY, "41", "C2", "06002", 8, 1, 0, 0);
    // Another núcleo, left out.
    row(TUESDAY, "10", "C5", "18000", 8, 9, 9, 0);

    Report r = report.report("41", MONDAY, TUESDAY);

    assertThat(r.aggregatedDays()).isEqualTo(2);
    assertThat(r.summary()).isEqualTo(new Stats(10L, 6, 2, 1, 3, 1320, 400));
    assertThat(r.summary().meanDelay()).isEqualTo(220.0);
    assertThat(r.lines())
        .extracting(LineStats::line, LineStats::color, s -> s.stats().observed())
        .containsExactly(tuple("C1", "73B6E0", 2L), tuple("C2", "E93CAC", 4L));
    assertThat(r.stops())
        .extracting(StopStats::stopId, StopStats::name, s -> s.stats().observed())
        .containsExactly(
            tuple("06002", "Alhama de Murcia", 0L),
            tuple("06005", "Lorca-San Diego", 3L),
            tuple("06006", "Lorca-Sutullena", 3L));
    assertThat(r.hours())
        .extracting(HourStats::weekday, HourStats::hour, h -> h.stats().observed())
        .containsExactly(tuple(1, 7, 3L), tuple(2, 8, 3L));
    assertThat(r.days())
        .extracting(DayStats::date, d -> d.stats().scheduled(), d -> d.stats().veryLate())
        .containsExactly(tuple(MONDAY, 6L, 0L), tuple(TUESDAY, 4L, 3L));
  }

  @Test
  void everyAggregatedDayShowsUpAndOnlyThose() {
    day(MONDAY, 100);
    day(TUESDAY, null);
    day(WEDNESDAY, 100);
    row(WEDNESDAY, "41", "C1", "06005", 7, 1, 1, 0);
    // Out of the range.
    day(MONDAY.minusDays(1), 100);
    row(MONDAY.minusDays(1), "41", "C1", "06005", 7, 5, 5, 0);

    Report r = report.report("41", MONDAY, WEDNESDAY);

    assertThat(r.aggregatedDays()).isEqualTo(3);
    // Monday had a schedule but nothing of this núcleo; Tuesday had no schedule at all.
    assertThat(r.days())
        .extracting(DayStats::date, d -> d.stats().scheduled(), d -> d.stats().observed())
        .containsExactly(tuple(MONDAY, 0L, 0L), tuple(TUESDAY, null, 0L), tuple(WEDNESDAY, 1L, 1L));
    assertThat(r.days().getFirst().stats().meanDelay()).isNull();
    assertThat(r.summary().observed()).isEqualTo(1);
  }

  @Test
  void withoutNucleoItCoversThemAll() {
    day(TUESDAY, 100);
    row(TUESDAY, "41", "C1", "06005", 7, 1, 1, 0);
    row(TUESDAY, "10", "C5", "18000", 8, 9, 9, 0);

    Report r = report.report(null, TUESDAY, TUESDAY);

    assertThat(r.summary().observed()).isEqualTo(10);
    // 18000 and C5 are not in murcia-mini: no name, no colour.
    assertThat(r.lines())
        .extracting(LineStats::nucleoId, LineStats::line, LineStats::color)
        .containsExactly(tuple("10", "C5", null), tuple("41", "C1", "73B6E0"));
    assertThat(r.stops())
        .extracting(StopStats::stopId, StopStats::name)
        .containsExactlyInAnyOrder(tuple("06005", "Lorca-San Diego"), tuple("18000", null));
  }

  @Test
  void availableSpansTheAggregatedDays() {
    assertThat(report.available()).isEmpty();
    assertThat(report.report("41", MONDAY, TUESDAY).summary())
        .isEqualTo(new Stats(null, 0, 0, 0, 0, 0, null));

    day(TUESDAY, 1);
    day(MONDAY, 1);

    assertThat(report.available()).contains(new Period(MONDAY, TUESDAY));
  }
}
