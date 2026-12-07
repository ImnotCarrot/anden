package dev.anden.api;

import dev.anden.gtfs.realtime.VehiclePosition;
import dev.anden.gtfs.realtime.VehiclePosition.VehicleStatus;
import java.time.Instant;

/**
 * Where a train is, in the trip view.
 *
 * @param status "stopped" at {@code stopId}, "incoming" to it or "in_transit" to it
 * @param positionAt when the position was measured
 */
record VehicleResponse(
    String id,
    String label,
    double lat,
    double lon,
    String status,
    String stopId,
    Instant positionAt) {

  static VehicleResponse of(VehiclePosition v) {
    return v == null
        ? null
        : new VehicleResponse(
            v.vehicleId(),
            v.label(),
            v.latitude(),
            v.longitude(),
            status(v.status()),
            v.stopId(),
            v.timestamp());
  }

  /** GTFS-RT statuses as readable values (D-014). */
  static String status(VehicleStatus status) {
    return switch (status) {
      case STOPPED_AT -> "stopped";
      case INCOMING_AT -> "incoming";
      case IN_TRANSIT_TO -> "in_transit";
    };
  }
}
