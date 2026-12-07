package dev.anden.gtfs.statics;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class ScheduleWindowTest {

  @Test
  void coversYesterdayTodayAndTomorrow() {
    ScheduleWindow window = ScheduleWindow.around(LocalDate.of(2027, 1, 1));

    assertThat(window.dates())
        .containsExactly(
            LocalDate.of(2026, 12, 31), LocalDate.of(2027, 1, 1), LocalDate.of(2027, 1, 2));
    assertThat(window.contains(LocalDate.of(2026, 12, 30))).isFalse();
    assertThat(window.contains(LocalDate.of(2027, 1, 3))).isFalse();
  }

  @Test
  void rejectsReversedRange() {
    assertThatIllegalArgumentException()
        .isThrownBy(() -> new ScheduleWindow(LocalDate.of(2027, 1, 2), LocalDate.of(2027, 1, 1)));
  }
}
