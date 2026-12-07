package dev.anden.live;

import java.time.Instant;
import java.time.LocalDate;

/**
 * A train leaving a stop, as on a station departures board.
 *
 * @param delaySeconds null when Renfe reports nothing for the trip (usually not started yet)
 * @param expectedAt scheduled time plus the delay, or the scheduled time when there is none
 * @param realtime true if the delay or cancellation comes from the realtime feed
 */
public record Departure(
    String tripId,
    LocalDate serviceDate,
    String routeId,
    String nucleoId,
    String line,
    String color,
    String textColor,
    String destination,
    Instant scheduledAt,
    Integer delaySeconds,
    Instant expectedAt,
    boolean canceled,
    boolean realtime) {}
