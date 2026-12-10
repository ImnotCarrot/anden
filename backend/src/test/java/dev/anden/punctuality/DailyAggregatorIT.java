package dev.anden.punctuality;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import dev.anden.TestcontainersConfiguration;
import dev.anden.gtfs.statics.GtfsTestImports;
import dev.anden.punctuality.DailyAggregator.DayTotals;
import dev.anden.punctuality.Observation.Evidence;
import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;

/**
 * Aggregation against the murcia-mini schedule (window 7-9 December). On the 8th the only train is
 * the C2 4141M84929C2: 11 stops from Murcia del Carmen to Águilas, so 10 departures.
 */
@SpringBootTest
@Import({TestcontainersConfiguration.class, GtfsTestImports.class})
class DailyAggregatorIT {

  static final LocalDate DAY = LocalDate.of(2026, 12, 8);
  static final String TRIP = "4141M84929C2";

  @Autowired DailyAggregator aggregator;
  @Autowired ObservationStore store;
  @Autowired GtfsTestImports imports;
  @Autowired JdbcClient jdbc;
  @TempDir Path tmp;

  @BeforeEach
  void setUp() {
    for (LocalDate day : store.partitions()) {
      store.dropPartition(day);
    }
    jdbc.sql("TRUNCATE punctuality_daily, punctuality_day").update();
    imports.importMurciaMini(DAY, tmp);
  }

  static Observation seen(
      LocalDate day, int sequence, String stop, String departure, int delay, Evidence evidence) {
    Instant scheduled = Instant.parse(day + "T" + departure + ":00Z");
    return new Observation(
        day,
        TRIP,
        sequence,
        stop,
        "41",
        "41T0027C2",
        "C2",
        scheduled,
        delay,
        evidence,
        scheduled.plusSeconds(delay));
  }

  /** The C2 seen at three stops on the 8th; times in UTC (Madrid is UTC+1). */
  void observeTheC2() {
    store.upsert(
        List.of(
            seen(DAY, 2, "06002", "20:35", 0, Evidence.STOPPED),
            seen(DAY, 4, "06005", "21:08", 30, Evidence.DEPARTED),
            seen(DAY, 5, "06006", "21:30", 120, Evidence.DEPARTED)));
  }

  record Daily(
      String stopId,
      short hour,
      Integer scheduled,
      int observed,
      int onTime,
      int late,
      int veryLate,
      long delaySum,
      Integer delayMax) {}

  List<Daily> daily(LocalDate day) {
    return jdbc.sql(
            """
            SELECT stop_id, hour, scheduled, observed, on_time, late, very_late, delay_sum, delay_max
            FROM punctuality_daily WHERE service_date = :day ORDER BY hour, stop_id
            """)
        .param("day", day)
        .query(Daily.class)
        .list();
  }

  @Test
  void countsTheDeparturesSeenAgainstTheSchedule() {
    observeTheC2();

    DayTotals totals = aggregator.aggregate(DAY);

    // Only departures count: the train stopped at 06002 but was not seen leaving it.
    assertThat(totals).isEqualTo(new DayTotals(3, 2, 10));
    List<Daily> rows = daily(DAY);
    assertThat(rows).hasSize(10).allSatisfy(row -> assertThat(row.scheduled()).isEqualTo(1));
    assertThat(rows)
        .filteredOn(row -> row.observed() > 0)
        .extracting(
            Daily::stopId,
            Daily::hour,
            Daily::onTime,
            Daily::late,
            Daily::veryLate,
            Daily::delaySum,
            Daily::delayMax)
        .containsExactly(
            tuple("06005", (short) 22, 1, 0, 0, 30L, 30),
            tuple("06006", (short) 22, 0, 1, 0, 120L, 120));
    assertThat(rows)
        .filteredOn(row -> row.stopId().equals("06002"))
        .singleElement()
        .satisfies(row -> assertThat(row.observed()).isZero());
    assertThat(rows).extracting(Daily::stopId).doesNotContain("07004");
  }

  @Test
  void aggregatingAgainGivesTheSameResult() {
    observeTheC2();
    aggregator.aggregate(DAY);
    List<Daily> first = daily(DAY);

    aggregator.aggregate(DAY);

    assertThat(daily(DAY)).isEqualTo(first);
    assertThat(aggregator.totals(DAY)).contains(new DayTotals(3, 2, 10));
  }

  @Test
  void withoutTheScheduleTheScheduledCountIsUnknown() {
    LocalDate later = LocalDate.of(2026, 12, 20);
    store.upsert(List.of(seen(later, 5, "06006", "21:30", 400, Evidence.DEPARTED)));

    DayTotals totals = aggregator.aggregate(later);

    assertThat(totals).isEqualTo(new DayTotals(1, 1, null));
    assertThat(daily(later))
        .singleElement()
        .satisfies(row -> {
          assertThat(row.scheduled()).isNull();
          assertThat(row.veryLate()).isEqualTo(1);
        });
  }

  @Test
  void pendingDaysAreThePastOnesNotAggregatedYet() {
    store.upsert(
        List.of(
            seen(DAY.minusDays(1), 5, "06006", "21:30", 0, Evidence.DEPARTED),
            seen(DAY, 5, "06006", "21:30", 0, Evidence.DEPARTED),
            seen(DAY.plusDays(1), 5, "06006", "21:30", 0, Evidence.DEPARTED)));
    aggregator.aggregate(DAY.minusDays(1));

    assertThat(aggregator.pending(DAY.plusDays(1))).containsExactly(DAY);
  }

  @Test
  void dropsOldDetailAfterAggregatingIt() {
    LocalDate today = DAY.plusDays(31);
    store.upsert(
        List.of(
            seen(DAY.minusDays(1), 5, "06006", "21:30", 0, Evidence.DEPARTED),
            seen(DAY, 5, "06006", "21:30", 0, Evidence.DEPARTED),
            seen(DAY.plusDays(1), 5, "06006", "21:30", 0, Evidence.DEPARTED)));
    aggregator.aggregate(DAY.minusDays(1));

    List<LocalDate> dropped = aggregator.dropOlderThan(today, 30);

    // Kept from today - 30 = 9 December on.
    assertThat(dropped).containsExactly(DAY.minusDays(1), DAY);
    assertThat(store.partitions()).containsExactly(DAY.plusDays(1));
    assertThat(aggregator.totals(DAY)).isPresent();
    assertThat(daily(DAY)).isNotEmpty();
  }
}
