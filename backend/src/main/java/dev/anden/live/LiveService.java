package dev.anden.live;

import dev.anden.gtfs.realtime.FeedKind;
import dev.anden.gtfs.realtime.RealtimeSnapshot;
import dev.anden.gtfs.realtime.RealtimeSnapshotUpdated;
import dev.anden.gtfs.realtime.TripUpdate;
import dev.anden.gtfs.realtime.VehiclePosition;
import dev.anden.gtfs.realtime.VehiclePosition.VehicleStatus;
import dev.anden.gtfs.statics.ScheduleCatalog;
import dev.anden.gtfs.statics.ScheduleCatalog.TripContext;
import dev.anden.gtfs.statics.ScheduleCatalog.TripStop;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;

/** Rebuilds the {@link LiveState} on every realtime snapshot with new data. */
@Service
public class LiveService {

  private static final Logger log = LoggerFactory.getLogger(LiveService.class);
  private static final int NUCLEO_DIGITS = 2;

  private final ScheduleCatalog catalog;
  private final Clock clock;
  private final ApplicationEventPublisher events;
  private final AtomicReference<LiveState> current;

  LiveService(ScheduleCatalog catalog, Clock clock, ApplicationEventPublisher events) {
    this.catalog = catalog;
    this.clock = clock;
    this.events = events;
    this.current = new AtomicReference<>(LiveState.empty(clock.instant()));
  }

  /** The latest state. Never null; empty until the first realtime read. */
  public LiveState current() {
    return current.get();
  }

  @EventListener
  void onSnapshot(RealtimeSnapshotUpdated event) {
    LiveState state;
    try {
      state = build(event.snapshot());
    } catch (RuntimeException e) {
      // Keep serving the previous state; the next snapshot retries.
      log.error("Cannot build the live state", e);
      return;
    }
    current.set(state);
    events.publishEvent(new LiveStateUpdated(state));
  }

  LiveState build(RealtimeSnapshot snapshot) {
    Set<TripStop> keys = new LinkedHashSet<>();
    for (VehiclePosition v : snapshot.vehicles()) {
      keys.add(new TripStop(v.tripId(), v.stopId()));
    }
    Map<TripStop, TripContext> contexts = catalog.tripContexts(keys, LocalDate.now(clock));

    List<LiveTrain> trains = new ArrayList<>(snapshot.vehicles().size());
    for (VehiclePosition v : snapshot.vehicles()) {
      TripContext context = contexts.get(new TripStop(v.tripId(), v.stopId()));
      TripUpdate update = snapshot.tripUpdates().get(v.tripId());
      trains.add(train(v, context, update));
    }
    trains.sort(Comparator.comparing(LiveTrain::nucleoId).thenComparing(LiveTrain::tripId));
    return new LiveState(
        snapshot.takenAt(), snapshot.status(FeedKind.VEHICLE_POSITIONS).feedTimestamp(), trains);
  }

  private static LiveTrain train(VehiclePosition v, TripContext context, TripUpdate update) {
    Instant scheduled = null;
    if (context != null) {
      scheduled =
          v.status() != VehicleStatus.INCOMING_AT && context.departureAt() != null
              ? context.departureAt()
              : context.arrivalAt();
    }
    Integer delay = delay(v, update);
    return new LiveTrain(
        v.tripId(),
        context != null ? context.nucleoId() : nucleoOf(v.tripId()),
        context != null ? context.routeId() : null,
        context != null ? context.line() : null,
        context != null ? context.color() : null,
        context != null ? context.textColor() : null,
        context != null ? context.destination() : null,
        v.vehicleId(),
        v.label(),
        v.latitude(),
        v.longitude(),
        v.status(),
        v.stopId(),
        context != null ? context.stopName() : null,
        scheduled,
        delay,
        scheduled != null && delay != null ? scheduled.plusSeconds(delay) : null,
        update != null && update.canceled(),
        v.timestamp(),
        context != null ? context.serviceDate() : null,
        context != null ? context.stopSequence() : null);
  }

  /** The prediction for the train's own stop if there is one, else the trip-level delay. */
  private static Integer delay(VehiclePosition v, TripUpdate update) {
    if (update == null) {
      return null;
    }
    for (TripUpdate.StopTimeUpdate stop : update.stops()) {
      if (stop.stopId() != null && stop.stopId().equals(v.stopId())) {
        Integer delay = stop.arrivalDelay() != null ? stop.arrivalDelay() : stop.departureDelay();
        if (delay != null) {
          return delay;
        }
      }
    }
    return update.delaySeconds();
  }

  /** Renfe's trip ids start with the núcleo, like route ids (see docs/DATA_SOURCES.md). */
  private static String nucleoOf(String tripId) {
    return tripId.length() >= NUCLEO_DIGITS ? tripId.substring(0, NUCLEO_DIGITS) : tripId;
  }
}
