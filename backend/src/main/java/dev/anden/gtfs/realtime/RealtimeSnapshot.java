package dev.anden.gtfs.realtime;

import java.time.Instant;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Immutable picture of the realtime feeds at one moment. When a feed fails, its previous data stays
 * in the snapshot and only its {@link FeedStatus} changes.
 *
 * @param takenAt when this snapshot was built
 * @param tripUpdates keyed by trip id
 */
public record RealtimeSnapshot(
    Instant takenAt,
    Map<FeedKind, FeedStatus> feeds,
    List<VehiclePosition> vehicles,
    Map<String, TripUpdate> tripUpdates,
    List<ServiceAlert> alerts) {

  public RealtimeSnapshot {
    feeds = Map.copyOf(feeds);
    vehicles = List.copyOf(vehicles);
    tripUpdates = Map.copyOf(tripUpdates);
    alerts = List.copyOf(alerts);
  }

  /** The state before any feed has been read. */
  public static RealtimeSnapshot empty(Instant at) {
    Map<FeedKind, FeedStatus> feeds = new EnumMap<>(FeedKind.class);
    for (FeedKind kind : FeedKind.values()) {
      feeds.put(kind, FeedStatus.never(kind));
    }
    return new RealtimeSnapshot(at, feeds, List.of(), Map.of(), List.of());
  }

  public FeedStatus status(FeedKind kind) {
    return feeds.get(kind);
  }
}
