package dev.anden.api;

import dev.anden.live.LiveState;
import dev.anden.live.LiveTrain;
import java.time.Instant;
import java.util.List;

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
   * @param status "incoming" to {@code stop}, "stopped" at it or "departed" from it
   * @param scheduledAt scheduled arrival at {@code stop} (departure when stopped there)
   * @param delay seconds, as reported by Renfe; null if unknown
   * @param expectedAt scheduledAt plus delay
   * @param positionAt when the position was measured
   */
  record TrainResponse(
      String tripId,
      String nucleo,
      LineResponse line,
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
          LineResponse.of(t.routeId(), t.line(), t.color(), t.textColor()),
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

    /** Statuses as readable values (D-014). */
    private static String status(LiveTrain t) {
      return switch (t.status()) {
        case STOPPED_AT -> "stopped";
        case INCOMING_AT -> "incoming";
        case DEPARTED_FROM -> "departed";
      };
    }
  }

  /**
   * @param label line and train number as Renfe shows it, e.g. "C2-84929"
   */
  record Vehicle(String id, String label) {}

  record Stop(String id, String name) {}
}
