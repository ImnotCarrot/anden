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

  /** File name of the feed relative to {@code anden.realtime.base-url}. */
  String path() {
    return path;
  }
}
