package dev.anden.live;

import dev.anden.gtfs.realtime.VehiclePosition;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/**
 * A trip with its schedule and what the realtime feeds say about it.
 *
 * @param realtime true if Renfe currently reports a delay or cancellation for the trip
 * @param vehicle current position; null if the train is not in the positions feed
 */
public record TripView(
    String tripId,
    LocalDate serviceDate,
    String routeId,
    String nucleoId,
    String line,
    String color,
    String textColor,
    String destination,
    boolean canceled,
    boolean realtime,
    VehiclePosition vehicle,
    List<Stop> stops) {

  public TripView {
    stops = List.copyOf(stops);
  }

  /**
   * One stop of the trip.
   *
   * @param delaySeconds delay expected at this stop; null if unknown, passed or cancelled
   * @param passed the train has already left this stop
   */
  public record Stop(
      int sequence,
      String stopId,
      String name,
      Instant arrivalAt,
      Instant departureAt,
      Integer delaySeconds,
      Instant expectedArrival,
      Instant expectedDeparture,
      boolean passed) {}
}
