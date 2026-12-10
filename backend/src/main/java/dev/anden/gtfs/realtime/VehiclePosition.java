package dev.anden.gtfs.realtime;

import java.time.Instant;

/**
 * Where a train is, as reported by the vehicle positions feed.
 *
 * @param tripId GTFS trip, matches {@code trip.trip_id}
 * @param vehicleId Renfe's train number
 * @param label line and train number, sometimes with the platform ({@code C5-23731-PLATF.(5)})
 * @param stopId the stop the {@code status} refers to; may be null
 * @param timestamp when the position was measured; may be null
 */
public record VehiclePosition(
    String tripId,
    String vehicleId,
    String label,
    double latitude,
    double longitude,
    VehicleStatus status,
    String stopId,
    Instant timestamp) {

  /**
   * Position of the train relative to {@code stopId}. Renfe cycles through the three at every stop:
   * incoming, stopped, departed (see {@link FeedMapper}).
   */
  public enum VehicleStatus {
    /** Approaching {@code stopId}. */
    INCOMING_AT,
    /** At {@code stopId}. */
    STOPPED_AT,
    /** Has just left {@code stopId} and is on its way to the next stop. */
    DEPARTED_FROM
  }
}
