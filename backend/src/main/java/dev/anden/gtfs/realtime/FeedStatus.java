package dev.anden.gtfs.realtime;

import java.time.Instant;

/**
 * Health of one feed after the last attempt to read it.
 *
 * @param feedTimestamp header timestamp of the data in use (when Renfe produced it); null until the
 *     first successful read
 * @param lastSuccessAt last time the feed was read (200 or 304)
 * @param lastAttemptAt last time a read was attempted
 * @param consecutiveFailures failed reads since the last success
 * @param lastError message of the last failure, null after a success
 * @param entities number of entities in the data in use
 */
public record FeedStatus(
    FeedKind kind,
    Instant feedTimestamp,
    Instant lastSuccessAt,
    Instant lastAttemptAt,
    int consecutiveFailures,
    String lastError,
    int entities) {

  static FeedStatus never(FeedKind kind) {
    return new FeedStatus(kind, null, null, null, 0, null, 0);
  }
}
