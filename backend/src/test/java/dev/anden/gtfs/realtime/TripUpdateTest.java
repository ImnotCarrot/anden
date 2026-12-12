package dev.anden.gtfs.realtime;

import static org.assertj.core.api.Assertions.assertThat;

import dev.anden.gtfs.realtime.TripUpdate.StopTimeUpdate;
import java.util.List;
import org.junit.jupiter.api.Test;

class TripUpdateTest {

  private static final TripUpdate UPDATE =
      new TripUpdate(
          "4141M84929C2",
          false,
          120,
          List.of(
              new StopTimeUpdate("06006", 5, 420, null, 480, null, false),
              new StopTimeUpdate("06007", 6, null, null, 300, null, false),
              new StopTimeUpdate("06008", 7, null, null, null, null, false)),
          null);

  @Test
  void prefersTheStopPredictionAndItsArrival() {
    assertThat(UPDATE.delayAt("06006")).isEqualTo(420);
    assertThat(UPDATE.delayAt("06007")).isEqualTo(300);
  }

  @Test
  void fallsBackToTheTripDelay() {
    assertThat(UPDATE.delayAt("06008")).isEqualTo(120);
    assertThat(UPDATE.delayAt("99999")).isEqualTo(120);
    assertThat(UPDATE.delayAt(null)).isEqualTo(120);
  }
}
