package dev.anden.gtfs.realtime;

import java.time.Instant;
import java.util.List;

/**
 * An incident notice. Renfe ties each one either to stops or to routes and only fills the
 * description, in Spanish.
 *
 * @param cause GTFS-RT cause name, null if not given
 * @param effect GTFS-RT effect name, null if not given
 * @param header short text, null if not given
 * @param description full text
 */
public record ServiceAlert(
    String id,
    List<ActivePeriod> activePeriods,
    List<String> routeIds,
    List<String> stopIds,
    String cause,
    String effect,
    String header,
    String description) {

  public ServiceAlert {
    activePeriods = List.copyOf(activePeriods);
    routeIds = List.copyOf(routeIds);
    stopIds = List.copyOf(stopIds);
  }

  /** True if the alert has no periods (always active) or one of them contains {@code instant}. */
  public boolean isActiveAt(Instant instant) {
    return activePeriods.isEmpty() || activePeriods.stream().anyMatch(p -> p.contains(instant));
  }

  /**
   * When an alert applies. Either bound may be null (open-ended).
   *
   * @param end exclusive
   */
  public record ActivePeriod(Instant start, Instant end) {

    public boolean contains(Instant instant) {
      return (start == null || !instant.isBefore(start)) && (end == null || instant.isBefore(end));
    }
  }
}
