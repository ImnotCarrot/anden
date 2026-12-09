package dev.anden.gtfs.realtime;

import dev.anden.gtfs.realtime.RealtimeFeedClient.FetchResult;
import io.micrometer.core.instrument.MeterRegistry;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import java.util.concurrent.locks.ReentrantLock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

/**
 * Holds the latest {@link RealtimeSnapshot} and refreshes it. Each feed is read on its own
 * schedule: every {@code interval} (or the feed's {@code max-age}, if longer) while it works, and
 * with exponential backoff after failures. A failing feed keeps its last good data and never stops
 * the others from being read.
 */
@Service
public class RealtimeFeeds {

  private static final Logger log = LoggerFactory.getLogger(RealtimeFeeds.class);

  private final RealtimeFeedClient client;
  private final RealtimeProperties properties;
  private final Clock clock;
  private final ApplicationEventPublisher events;
  private final MeterRegistry meters;
  private final ReentrantLock lock = new ReentrantLock();
  private final Map<FeedKind, FeedState> states = new EnumMap<>(FeedKind.class);
  private final AtomicReference<RealtimeSnapshot> current;

  private List<VehiclePosition> vehicles = List.of();
  private Map<String, TripUpdate> tripUpdates = Map.of();
  private List<ServiceAlert> alerts = List.of();

  RealtimeFeeds(
      RealtimeFeedClient client,
      RealtimeProperties properties,
      Clock clock,
      ApplicationEventPublisher events,
      MeterRegistry meters) {
    this.client = client;
    this.properties = properties;
    this.clock = clock;
    this.events = events;
    this.meters = meters;
    for (FeedKind kind : FeedKind.values()) {
      states.put(kind, new FeedState(kind));
    }
    this.current = new AtomicReference<>(RealtimeSnapshot.empty(clock.instant()));
  }

  /** The latest snapshot. Never null; empty until the first successful read. */
  public RealtimeSnapshot snapshot() {
    return current.get();
  }

  /**
   * Reads the feeds that are due. Cheap when none is: meant to be called every second or so.
   * Concurrent calls are skipped rather than queued.
   */
  void poll() {
    if (!lock.tryLock()) {
      return;
    }
    try {
      boolean attempted = false;
      boolean changed = false;
      for (FeedState state : states.values()) {
        Instant now = clock.instant();
        if (now.isBefore(state.nextAttemptAt)) {
          continue;
        }
        attempted = true;
        changed |= read(state, now);
      }
      if (!attempted) {
        return;
      }
      Map<FeedKind, FeedStatus> statuses = new EnumMap<>(FeedKind.class);
      states.forEach((kind, state) -> statuses.put(kind, state.status));
      RealtimeSnapshot snapshot =
          new RealtimeSnapshot(clock.instant(), statuses, vehicles, tripUpdates, alerts);
      current.set(snapshot);
      if (changed) {
        events.publishEvent(new RealtimeSnapshotUpdated(snapshot));
      }
    } finally {
      lock.unlock();
    }
  }

  /** Returns true if the feed brought new data. */
  private boolean read(FeedState state, Instant now) {
    FeedStatus before = state.status;
    try {
      FetchResult result = client.fetch(state.kind, state.etag);
      boolean changed = false;
      Instant feedTimestamp = before.feedTimestamp();
      int entities = before.entities();
      if (result instanceof FetchResult.Modified modified) {
        state.etag = modified.etag();
        feedTimestamp = FeedMapper.feedTimestamp(modified.message());
        entities = store(state.kind, modified);
        changed = true;
      }
      count(state.kind, changed ? "modified" : "not_modified");
      if (before.consecutiveFailures() > 0) {
        log.info("{} feed recovered after {} failures", state.kind, before.consecutiveFailures());
      }
      state.status = new FeedStatus(state.kind, feedTimestamp, now, now, 0, null, entities);
      state.nextAttemptAt = now.plus(max(properties.interval(), result.maxAge().orElse(null)));
      return changed;
    } catch (RuntimeException e) {
      count(state.kind, "error");
      int failures = before.consecutiveFailures() + 1;
      Duration wait = backoff(failures);
      String error = e.getMessage() != null ? e.getMessage() : e.toString();
      state.status =
          new FeedStatus(
              state.kind,
              before.feedTimestamp(),
              before.lastSuccessAt(),
              now,
              failures,
              error,
              before.entities());
      state.nextAttemptAt = now.plus(wait);
      if (failures == 1) {
        log.warn("{} feed failed, retrying in {}: {}", state.kind, wait, error);
      } else {
        log.debug("{} feed failed {} times in a row: {}", state.kind, failures, error);
      }
      return false;
    }
  }

  private void count(FeedKind kind, String outcome) {
    meters.counter("anden.realtime.reads", "feed", kind.id(), "outcome", outcome).increment();
  }

  private int store(FeedKind kind, FetchResult.Modified modified) {
    return switch (kind) {
      case VEHICLE_POSITIONS -> {
        vehicles = List.copyOf(FeedMapper.vehicles(modified.message()));
        yield vehicles.size();
      }
      case TRIP_UPDATES -> {
        tripUpdates = Map.copyOf(FeedMapper.tripUpdates(modified.message()));
        yield tripUpdates.size();
      }
      case ALERTS -> {
        alerts = List.copyOf(FeedMapper.alerts(modified.message()));
        yield alerts.size();
      }
    };
  }

  /** interval × 2^failures, capped at {@code maxBackoff}: 1 min, 2 min, 4 min, 5 min… */
  Duration backoff(int failures) {
    Duration wait = properties.interval();
    for (int i = 0; i < failures && wait.compareTo(properties.maxBackoff()) < 0; i++) {
      wait = wait.multipliedBy(2);
    }
    return wait.compareTo(properties.maxBackoff()) > 0 ? properties.maxBackoff() : wait;
  }

  private static Duration max(Duration a, Duration b) {
    return b == null || a.compareTo(b) >= 0 ? a : b;
  }

  /** Mutable per-feed bookkeeping, only touched while holding {@code lock}. */
  private static final class FeedState {
    final FeedKind kind;
    String etag;
    Instant nextAttemptAt = Instant.MIN;
    FeedStatus status;

    FeedState(FeedKind kind) {
      this.kind = kind;
      this.status = FeedStatus.never(kind);
    }
  }
}
