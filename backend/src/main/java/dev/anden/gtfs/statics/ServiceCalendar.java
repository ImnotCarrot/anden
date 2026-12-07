package dev.anden.gtfs.statics;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.zip.ZipFile;

/**
 * Which dates of the window each {@code service_id} runs on, from {@code calendar.txt} and the
 * optional {@code calendar_dates.txt} exceptions. Renfe publishes one service per date, but the
 * general GTFS rules are applied so a change in their export does not break the import.
 */
final class ServiceCalendar {

  private static final DateTimeFormatter GTFS_DATE = DateTimeFormatter.BASIC_ISO_DATE;
  private static final List<String> WEEKDAYS =
      List.of("monday", "tuesday", "wednesday", "thursday", "friday", "saturday", "sunday");

  private final Map<String, Set<LocalDate>> datesByService = new HashMap<>();

  private ServiceCalendar() {}

  static ServiceCalendar read(ZipFile zip, ScheduleWindow window) {
    ServiceCalendar calendar = new ServiceCalendar();
    boolean hasCalendar =
        GtfsTable.forEachIfPresent(
            zip,
            "calendar.txt",
            row -> {
              LocalDate start = date(row, "start_date");
              LocalDate end = date(row, "end_date");
              window
                  .dates()
                  .filter(d -> !d.isBefore(start) && !d.isAfter(end))
                  .filter(d -> "1".equals(row.get(column(d.getDayOfWeek()))))
                  .forEach(d -> calendar.add(row.required("service_id"), d));
            });
    boolean hasExceptions =
        GtfsTable.forEachIfPresent(
            zip,
            "calendar_dates.txt",
            row -> {
              LocalDate date = date(row, "date");
              if (!window.contains(date)) {
                return;
              }
              String service = row.required("service_id");
              switch (row.required("exception_type")) {
                case "1" -> calendar.add(service, date);
                case "2" -> calendar.remove(service, date);
                default ->
                    throw new GtfsFormatException(row.location() + ": unknown exception_type");
              }
            });
    if (!hasCalendar && !hasExceptions) {
      throw new GtfsFormatException("Neither calendar.txt nor calendar_dates.txt is present");
    }
    return calendar;
  }

  /** Dates of the window the service runs on, in order; empty if none. */
  Set<LocalDate> datesOf(String serviceId) {
    return datesByService.getOrDefault(serviceId, Set.of());
  }

  private void add(String service, LocalDate date) {
    datesByService.computeIfAbsent(service, s -> new TreeSet<>()).add(date);
  }

  private void remove(String service, LocalDate date) {
    Set<LocalDate> dates = datesByService.get(service);
    if (dates != null) {
      dates.remove(date);
    }
  }

  private static String column(DayOfWeek day) {
    return WEEKDAYS.get(day.getValue() - 1);
  }

  private static LocalDate date(GtfsTable.Row row, String column) {
    try {
      return LocalDate.parse(row.required(column), GTFS_DATE);
    } catch (java.time.format.DateTimeParseException e) {
      throw new GtfsFormatException(row.location() + ": invalid " + column, e);
    }
  }
}
