package dev.anden.gtfs.statics;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;

/**
 * A GTFS time of day: {@code HH:MM:SS} measured from "noon minus 12h" of the service day, so it can
 * exceed 24:00 for trips that run past midnight.
 */
public record GtfsTime(int seconds) {

  public GtfsTime {
    if (seconds < 0) {
      throw new IllegalArgumentException("GTFS time cannot be negative: " + seconds);
    }
  }

  /** Parses {@code H:MM:SS} or {@code HH:MM:SS}; returns {@code null} for a blank value. */
  public static GtfsTime parse(String value) {
    if (value == null || value.isBlank()) {
      return null;
    }
    String[] parts = value.strip().split(":");
    if (parts.length != 3) {
      throw new IllegalArgumentException("Invalid GTFS time: '" + value + "'");
    }
    try {
      int hours = Integer.parseInt(parts[0]);
      int minutes = Integer.parseInt(parts[1]);
      int secs = Integer.parseInt(parts[2]);
      if (minutes > 59 || secs > 59 || hours < 0 || minutes < 0 || secs < 0) {
        throw new IllegalArgumentException("Invalid GTFS time: '" + value + "'");
      }
      return new GtfsTime(hours * 3600 + minutes * 60 + secs);
    } catch (NumberFormatException e) {
      throw new IllegalArgumentException("Invalid GTFS time: '" + value + "'", e);
    }
  }

  /**
   * Resolves this time on a service date. Per the GTFS reference the origin is "noon minus 12h"
   * local time, not midnight: on the days the clocks change they differ by one hour.
   */
  public Instant on(LocalDate serviceDate, ZoneId zone) {
    return serviceDate
        .atTime(LocalTime.NOON)
        .atZone(zone)
        .toInstant()
        .minusSeconds(12 * 3600L)
        .plusSeconds(seconds);
  }
}
