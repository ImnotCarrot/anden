package dev.anden.gtfs.statics;

import java.time.LocalDate;
import java.util.stream.Stream;

/** Inclusive range of service dates kept in the database. */
public record ScheduleWindow(LocalDate start, LocalDate end) {

  public ScheduleWindow {
    if (end.isBefore(start)) {
      throw new IllegalArgumentException("Window ends before it starts: " + start + ".." + end);
    }
  }

  /**
   * Yesterday, today and tomorrow. Yesterday is needed because trips that started before midnight
   * still run (GTFS times past 24:00) and their delays are recorded against yesterday's date.
   */
  public static ScheduleWindow around(LocalDate today) {
    return new ScheduleWindow(today.minusDays(1), today.plusDays(1));
  }

  public boolean contains(LocalDate date) {
    return !date.isBefore(start) && !date.isAfter(end);
  }

  public Stream<LocalDate> dates() {
    return start.datesUntil(end.plusDays(1));
  }
}
