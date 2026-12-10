package dev.anden.punctuality;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import dev.anden.TestcontainersConfiguration;
import dev.anden.punctuality.Observation.Evidence;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class ObservationStoreIT {

  static final LocalDate DAY = LocalDate.of(2026, 12, 10);
  static final Instant DEPARTURE = Instant.parse("2026-12-10T10:30:00Z");
  static final Instant T0 = Instant.parse("2026-12-10T10:29:00Z");

  @Autowired ObservationStore store;
  @Autowired JdbcClient jdbc;

  @BeforeEach
  void empty() {
    jdbc.sql("TRUNCATE punctuality_observation").update();
  }

  static Observation seen(Evidence evidence, int delay, int secondsLater) {
    return seen(DAY, "1043J19624C5", evidence, delay, secondsLater);
  }

  static Observation seen(
      LocalDate day, String trip, Evidence evidence, int delay, int secondsLater) {
    return new Observation(
        day,
        trip,
        12,
        "18000",
        "10",
        "10T0018C5",
        "C5",
        DEPARTURE,
        delay,
        evidence,
        T0.plusSeconds(secondsLater));
  }

  record Row(int delaySecs, short evidence, Instant observedAt) {}

  List<Row> rows() {
    return jdbc.sql("SELECT delay_secs, evidence, observed_at FROM punctuality_observation")
        .query(Row.class)
        .list();
  }

  @Test
  void keepsTheStrongestEvidenceAndTheFirstTimeItWasSeen() {
    // A train coming in, stopping and leaving Atocha, as Renfe reports it every 30 s.
    assertThat(store.upsert(List.of(seen(Evidence.INCOMING, 0, 0)))).isEqualTo(1);
    assertThat(store.upsert(List.of(seen(Evidence.INCOMING, 60, 30)))).isZero();
    assertThat(store.upsert(List.of(seen(Evidence.STOPPED, 60, 60)))).isEqualTo(1);
    assertThat(store.upsert(List.of(seen(Evidence.STOPPED, 120, 90)))).isZero();
    assertThat(store.upsert(List.of(seen(Evidence.DEPARTED, 120, 120)))).isEqualTo(1);
    // Still "departed from Atocha" on the way to the next stop: the delay keeps growing.
    assertThat(store.upsert(List.of(seen(Evidence.DEPARTED, 180, 150)))).isZero();
    // A GPS jump back to the platform does not undo the departure.
    assertThat(store.upsert(List.of(seen(Evidence.STOPPED, 240, 180)))).isZero();

    assertThat(rows())
        .extracting(Row::delaySecs, Row::evidence, Row::observedAt)
        .containsExactly(tuple(120, (short) 2, T0.plusSeconds(120)));
  }

  @Test
  void writingTheSameSnapshotTwiceChangesNothing() {
    List<Observation> snapshot =
        List.of(seen(DAY, "A", Evidence.STOPPED, 60, 0), seen(DAY, "B", Evidence.DEPARTED, -60, 0));

    assertThat(store.upsert(snapshot)).isEqualTo(2);
    assertThat(store.upsert(snapshot)).isZero();
    assertThat(rows()).hasSize(2);
  }

  @Test
  void createsOnePartitionPerServiceDate() {
    store.upsert(
        List.of(
            seen(DAY.minusDays(1), "night", Evidence.DEPARTED, 0, 0),
            seen(DAY, "day", Evidence.DEPARTED, 0, 0)));

    assertThat(store.partitions()).contains(DAY.minusDays(1), DAY);
    assertThat(
            jdbc.sql("SELECT count(*) FROM punctuality_observation_20261209")
                .query(Integer.class)
                .single())
        .isEqualTo(1);
  }
}
