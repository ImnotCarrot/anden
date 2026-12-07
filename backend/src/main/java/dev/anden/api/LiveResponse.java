package dev.anden.api;

import dev.anden.live.LiveState;
import dev.anden.live.LiveTrain;
import java.time.Instant;
import java.util.List;
import java.util.Locale;

/**
 * Trains in service, as sent by {@code /api/live} and by each event of {@code /api/live/stream}.
 *
 * @param takenAt when anden built this state
 * @param positionsAt when Renfe produced the positions; null before the first read
 * @param nucleo the requested núcleo, null for all of Spain
 */
record LiveResponse(
    Instant takenAt, Instant positionsAt, String nucleo, List<TrainResponse> trains) {

  static LiveResponse from(LiveState state, String nucleo) {
    return new LiveResponse(
        state.takenAt(),
        state.positionsAt(),
        nucleo,
        state.trains(nucleo).stream().map(TrainResponse::from).toList());
  }

  /**
   * @param status "stopped" at {@code stop}, "incoming" to it or "in_transit" to it
   * @param scheduledAt scheduled arrival at {@code stop} (departure when stopped there)
   * @param delay seconds, as reported by Renfe; null if unknown
   * @param expectedAt scheduledAt plus delay
   * @param positionAt when the position was measured
   */
  record TrainResponse(
      String tripId,
      String nucleo,
      Line line,
      String destination,
      Vehicle vehicle,
      double lat,
      double lon,
      String status,
      Stop stop,
      Instant scheduledAt,
      Integer delay,
      Instant expectedAt,
      boolean canceled,
      Instant positionAt) {

    static TrainResponse from(LiveTrain t) {
      return new TrainResponse(
          t.tripId(),
          t.nucleoId(),
          t.routeId() == null
              ? null
              : new Line(t.routeId(), t.line(), hex(t.color()), hex(t.textColor())),
          t.destination(),
          new Vehicle(t.vehicleId(), t.label()),
          t.latitude(),
          t.longitude(),
          status(t),
          t.stopId() == null ? null : new Stop(t.stopId(), t.stopName()),
          t.scheduledAt(),
          t.delaySeconds(),
          t.expectedAt(),
          t.canceled(),
          t.positionAt());
    }

    private static String status(LiveTrain t) {
      return switch (t.status()) {
        case STOPPED_AT -> "stopped";
        case INCOMING_AT -> "incoming";
        case IN_TRANSIT_TO -> "in_transit";
      };
    }

    private static String hex(String color) {
      return color == null ? null : "#" + color.toUpperCase(Locale.ROOT);
    }
  }

  /**
   * @param name short name, e.g. "C1"
   */
  record Line(String id, String name, String color, String textColor) {}

  /**
   * @param label line and train number as Renfe shows it, e.g. "C2-84929"
   */
  record Vehicle(String id, String label) {}

  record Stop(String id, String name) {}
}
