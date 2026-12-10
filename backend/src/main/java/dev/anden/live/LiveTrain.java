package dev.anden.live;

import dev.anden.gtfs.realtime.VehiclePosition.VehicleStatus;
import java.time.Instant;
import java.time.LocalDate;

/**
 * A train in service right now, with its schedule context. Schedule fields are null when the trip
 * is not in the imported window.
 *
 * @param nucleoId always known: Renfe's trip ids start with the núcleo
 * @param line short name, e.g. "C1"
 * @param color line colour without '#', e.g. "73B6E0"
 * @param stopId the stop {@code status} refers to
 * @param scheduledAt scheduled arrival at {@code stopId}; departure if the train is stopped there
 *     or has left it
 * @param delaySeconds reported delay; null if the trip updates feed has none for this train
 * @param expectedAt {@code scheduledAt + delaySeconds}; null if either is unknown
 * @param positionAt when the position was measured
 * @param serviceDate of the trip in the schedule; null if it is not in the imported window
 * @param stopSequence of {@code stopId} within the trip; null if unknown
 */
public record LiveTrain(
    String tripId,
    String nucleoId,
    String routeId,
    String line,
    String color,
    String textColor,
    String destination,
    String vehicleId,
    String label,
    double latitude,
    double longitude,
    VehicleStatus status,
    String stopId,
    String stopName,
    Instant scheduledAt,
    Integer delaySeconds,
    Instant expectedAt,
    boolean canceled,
    Instant positionAt,
    LocalDate serviceDate,
    Integer stopSequence) {}
