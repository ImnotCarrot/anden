package dev.anden.alerts;

import dev.anden.gtfs.realtime.ServiceAlert.ActivePeriod;
import java.time.Instant;
import java.util.Collection;
import java.util.List;

/**
 * An incident notice with its lines and stops resolved against the schedule. The text is kept
 * exactly as Renfe publishes it.
 *
 * @param periods when it applies; empty means always
 * @param cause GTFS-RT cause name, null if not given (Renfe never gives one)
 * @param effect GTFS-RT effect name, null if not given
 * @param nucleoIds núcleos of its lines and stops, sorted
 */
public record ActiveAlert(
    String id,
    List<ActivePeriod> periods,
    String cause,
    String effect,
    String header,
    String description,
    List<String> nucleoIds,
    List<Line> lines,
    List<Stop> stops) {

  public ActiveAlert {
    periods = List.copyOf(periods);
    nucleoIds = List.copyOf(nucleoIds);
    lines = List.copyOf(lines);
    stops = List.copyOf(stops);
  }

  public boolean isActiveAt(Instant instant) {
    return periods.isEmpty() || periodAt(instant) != null;
  }

  /** The period that contains {@code instant}; null if none does or there are no periods. */
  public ActivePeriod periodAt(Instant instant) {
    return periods.stream().filter(p -> p.contains(instant)).findFirst().orElse(null);
  }

  /** Latest start of its periods, used to show the newest notices first; null if none has one. */
  Instant latestStart() {
    return periods.stream()
        .map(ActivePeriod::start)
        .filter(start -> start != null)
        .max(Instant::compareTo)
        .orElse(null);
  }

  public boolean concernsNucleo(String nucleoId) {
    return nucleoIds.contains(nucleoId);
  }

  public boolean concernsRoute(String routeId) {
    return lines.stream().anyMatch(line -> line.routeIds().contains(routeId));
  }

  /** Tied to the stop itself or to one of the routes that call there. */
  public boolean concernsStop(String stopId, Collection<String> routeIdsAtStop) {
    return stops.stream().anyMatch(stop -> stop.id().equals(stopId))
        || routeIdsAtStop.stream().anyMatch(this::concernsRoute);
  }

  /**
   * One line of a núcleo, grouping the route variants Renfe lists separately (one per direction or
   * branch: {@code 10T0017C5} and {@code 10T0018C5} are both the C5).
   *
   * @param name short name, e.g. "C5"
   * @param color hex without '#', null if the route is not in the schedule
   * @param routeIds the alert's routes of this line
   */
  public record Line(
      String nucleoId, String name, String color, String textColor, List<String> routeIds) {

    public Line {
      routeIds = List.copyOf(routeIds);
    }
  }

  /**
   * @param name null if the stop is not served in the current schedule window
   * @param nucleoIds núcleos that serve it
   */
  public record Stop(String id, String name, List<String> nucleoIds) {

    public Stop {
      nucleoIds = List.copyOf(nucleoIds);
    }
  }
}
