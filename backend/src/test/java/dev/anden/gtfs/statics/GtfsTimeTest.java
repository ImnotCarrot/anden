package dev.anden.gtfs.statics;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class GtfsTimeTest {

  private static final ZoneId MADRID = ZoneId.of("Europe/Madrid");

  @ParameterizedTest
  @CsvSource({"00:00:00,0", "08:05:09,29109", "8:05:09,29109", "24:01:00,86460", "25:09:00,90540"})
  void parsesTimesIncludingPastMidnight(String text, int seconds) {
    assertThat(GtfsTime.parse(text)).isEqualTo(new GtfsTime(seconds));
  }

  @Test
  void blankIsNull() {
    assertThat(GtfsTime.parse("   ")).isNull();
    assertThat(GtfsTime.parse(null)).isNull();
  }

  @ParameterizedTest
  @ValueSource(strings = {"8:05", "08:60:00", "08:00:60", "aa:00:00", "-1:00:00"})
  void rejectsMalformedTimes(String text) {
    assertThatIllegalArgumentException().isThrownBy(() -> GtfsTime.parse(text));
  }

  @Test
  void resolvesOnAnOrdinaryDay() {
    assertThat(local(GtfsTime.parse("21:00:00"), LocalDate.of(2026, 12, 7)))
        .isEqualTo(LocalDateTime.of(2026, 12, 7, 21, 0));
  }

  @Test
  void timesPastMidnightFallOnTheNextDay() {
    assertThat(local(GtfsTime.parse("25:09:00"), LocalDate.of(2026, 12, 7)))
        .isEqualTo(LocalDateTime.of(2026, 12, 8, 1, 9));
  }

  @Test
  void keepsWallClockTimeOnTheDayClocksGoBack() {
    // 2026-10-25: 03:00 CEST -> 02:00 CET. Midnight and "noon minus 12h" differ by one hour.
    LocalDate day = LocalDate.of(2026, 10, 25);
    assertThat(local(GtfsTime.parse("08:00:00"), day)).isEqualTo(day.atTime(8, 0));
    assertThat(local(GtfsTime.parse("23:30:00"), day)).isEqualTo(day.atTime(23, 30));
  }

  @Test
  void keepsWallClockTimeOnTheDayClocksGoForward() {
    // 2027-03-28: 02:00 CET -> 03:00 CEST.
    LocalDate day = LocalDate.of(2027, 3, 28);
    assertThat(local(GtfsTime.parse("08:00:00"), day)).isEqualTo(day.atTime(8, 0));
    assertThat(local(GtfsTime.parse("24:30:00"), day))
        .isEqualTo(LocalDateTime.of(2027, 3, 29, 0, 30));
  }

  private static LocalDateTime local(GtfsTime time, LocalDate serviceDate) {
    return LocalDateTime.ofInstant(time.on(serviceDate, MADRID), MADRID);
  }
}
