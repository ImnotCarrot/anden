package dev.anden.gtfs.realtime;

/** The three GTFS-Realtime feeds published by Renfe, each read independently. */
public enum FeedKind {
  VEHICLE_POSITIONS("vehicle_positions.pb"),
  TRIP_UPDATES("trip_updates.pb"),
  ALERTS("alerts.pb");

  private final String path;

  FeedKind(String path) {
    this.path = path;
  }

  /** Name used in metrics and health details, e.g. {@code vehicle_positions}. */
  String id() {
    return name().toLowerCase(java.util.Locale.ROOT);
  }

  /** File name of the feed relative to {@code anden.realtime.base-url}. */
  String path() {
    return path;
  }
}
