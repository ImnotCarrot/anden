package dev.anden.gtfs.realtime;

import java.time.Instant;
import java.util.List;

/**
 * Delay or cancellation of a trip. Renfe sends a trip-level delay and usually a single stop update
 * for the next stop; cancelled trips come without stop updates.
 *
 * @param delaySeconds trip-level delay, null if the feed did not give one
 * @param timestamp when the update was produced; may be null
 */
public record TripUpdate(
    String tripId,
    boolean canceled,
    Integer delaySeconds,
    List<StopTimeUpdate> stops,
    Instant timestamp) {

  public TripUpdate {
    stops = List.copyOf(stops);
  }

  /** Delay predicted for a stop, else the trip-level delay; null if neither is known. */
  public Integer delayAt(String stopId) {
    for (StopTimeUpdate stop : stops) {
      if (stopId != null && stopId.equals(stop.stopId())) {
        Integer delay = stop.arrivalDelay() != null ? stop.arrivalDelay() : stop.departureDelay();
        if (delay != null) {
          return delay;
        }
      }
    }
    return delaySeconds;
  }

  /**
   * Prediction for one stop of the trip. Delays are in seconds; times and delays are null when the
   * feed omits them.
   *
   * @param skipped the train will not stop here
   */
  public record StopTimeUpdate(
      String stopId,
      Integer stopSequence,
      Integer arrivalDelay,
      Instant arrivalTime,
      Integer departureDelay,
      Instant departureTime,
      boolean skipped) {}
}
