package dev.anden.punctuality;

import java.time.Instant;
import java.time.LocalDate;

/**
 * The delay of one train at one stop, as seen in one snapshot.
 *
 * @param scheduledAt scheduled departure from the stop, or arrival if the train was coming in
 * @param delaySeconds the delay Renfe reported for the train at that moment
 * @param observedAt when the position was measured
 */
record Observation(
    LocalDate serviceDate,
    String tripId,
    int stopSequence,
    String stopId,
    String nucleoId,
    String routeId,
    String line,
    Instant scheduledAt,
    int delaySeconds,
    Evidence evidence,
    Instant observedAt) {

  /**
   * How sure the observation is that the train was at the stop, from weakest to strongest. A
   * stronger one replaces a weaker one; between equals, the first stays.
   */
  enum Evidence {
    /** Coming into the stop: it may still be held before reaching it. */
    INCOMING,
    /** At the platform. */
    STOPPED,
    /** Has just left: the delay is the departure delay. */
    DEPARTED;

    /** Stored value; the order is what decides which observation stays. */
    short code() {
      return (short) ordinal();
    }
  }
}
