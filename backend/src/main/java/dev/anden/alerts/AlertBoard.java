package dev.anden.alerts;

import java.time.Instant;
import java.util.List;

/**
 * Every notice of the last alerts feed read, resolved and sorted newest first. Notices whose period
 * has not started are kept: whether a notice is active is decided when it is read.
 *
 * @param feedTimestamp when Renfe produced the alerts feed in use; null before the first read
 */
public record AlertBoard(Instant feedTimestamp, List<ActiveAlert> alerts) {

  public AlertBoard {
    alerts = List.copyOf(alerts);
  }

  static AlertBoard empty() {
    return new AlertBoard(null, List.of());
  }
}
