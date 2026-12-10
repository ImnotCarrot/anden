package dev.anden.live;

import dev.anden.gtfs.realtime.RealtimeFeeds;
import dev.anden.gtfs.realtime.RealtimeSnapshot;
import dev.anden.gtfs.realtime.TripUpdate;
import dev.anden.gtfs.realtime.VehiclePosition;
import dev.anden.gtfs.realtime.VehiclePosition.VehicleStatus;
import dev.anden.gtfs.statics.ScheduleCatalog;
import dev.anden.gtfs.statics.ScheduleCatalog.ScheduledDeparture;
import dev.anden.gtfs.statics.ScheduleCatalog.ScheduledStop;
import dev.anden.gtfs.statics.ScheduleCatalog.TripSchedule;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;

/**
 * A trip's stops and a stop's departures, with the delays and cancellations of the realtime feed.
 *
 * <p>Renfe only predicts the next stop of each train (plus a trip-level delay), so that delay is
 * carried over to the following stops. Stops already passed get no delay: the feed does not say
 * when the train actually left them.
 */
@Service
public class TripService {

  /** Departures are looked up this far back, so late trains still show. */
  private static final Duration LOOK_BACK = Duration.ofHours(2);

  private static final Duration LOOK_AHEAD = Duration.ofHours(3);

  private final ScheduleCatalog catalog;
  private final RealtimeFeeds realtime;
  private final Clock clock;

  TripService(ScheduleCatalog catalog, RealtimeFeeds realtime, Clock clock) {
    this.catalog = catalog;
    this.realtime = realtime;
    this.clock = clock;
  }

  public Optional<TripView> trip(String tripId) {
    Optional<TripSchedule> found = catalog.trip(tripId, LocalDate.now(clock));
    if (found.isEmpty()) {
      return Optional.empty();
    }
    TripSchedule schedule = found.get();
    RealtimeSnapshot snapshot = realtime.snapshot();
    TripUpdate update = snapshot.tripUpdates().get(tripId);
    VehiclePosition vehicle =
        snapshot.vehicles().stream()
            .filter(v -> v.tripId().equals(tripId))
            .findFirst()
            .orElse(null);
    boolean canceled = update != null && update.canceled();

    int current = currentSequence(schedule.stops(), vehicle, update);
    Integer delay = canceled ? null : upcomingDelay(schedule.stops(), current, update);
    Instant now = clock.instant();

    List<TripView.Stop> stops = new ArrayList<>(schedule.stops().size());
    for (ScheduledStop stop : schedule.stops()) {
      boolean passed =
          current > 0 ? stop.sequence() < current : !canceled && isPastByTime(stop, now, delay);
      Integer stopDelay = passed ? null : delay;
      stops.add(
          new TripView.Stop(
              stop.sequence(),
              stop.stopId(),
              stop.name(),
              stop.arrivalAt(),
              stop.departureAt(),
              stopDelay,
              plus(stop.arrivalAt(), stopDelay),
              plus(stop.departureAt(), stopDelay),
              passed));
    }
    return Optional.of(
        new TripView(
            schedule.tripId(),
            schedule.serviceDate(),
            schedule.routeId(),
            schedule.nucleoId(),
            schedule.line(),
            schedule.color(),
            schedule.textColor(),
            schedule.destination(),
            canceled,
            update != null,
            vehicle,
            stops));
  }

  /**
   * The next {@code limit} departures from a stop by expected time, including cancelled trains
   * whose scheduled time has not passed.
   */
  public List<Departure> departures(String stopId, int limit) {
    Instant now = clock.instant();
    RealtimeSnapshot snapshot = realtime.snapshot();
    List<Departure> departures = new ArrayList<>();
    for (ScheduledDeparture d :
        catalog.departures(stopId, now.minus(LOOK_BACK), now.plus(LOOK_AHEAD))) {
      TripUpdate update = snapshot.tripUpdates().get(d.tripId());
      boolean canceled = update != null && update.canceled();
      Integer delay = canceled ? null : delayAt(stopId, update);
      Instant expected = plus(d.departureAt(), delay);
      Instant relevant = canceled ? d.departureAt() : expected;
      if (relevant.isBefore(now)) {
        continue;
      }
      departures.add(
          new Departure(
              d.tripId(),
              d.serviceDate(),
              d.routeId(),
              d.nucleoId(),
              d.line(),
              d.color(),
              d.textColor(),
              d.destination(),
              d.departureAt(),
              delay,
              expected,
              canceled,
              update != null));
    }
    departures.sort(
        Comparator.comparing(Departure::expectedAt).thenComparing(Departure::scheduledAt));
    return departures.size() > limit ? departures.subList(0, limit) : departures;
  }

  /**
   * Stops with a lower sequence have been left: from the vehicle position or else from the stop the
   * trip update predicts; 0 if neither is known.
   */
  private static int currentSequence(
      List<ScheduledStop> stops, VehiclePosition vehicle, TripUpdate update) {
    if (vehicle != null && vehicle.stopId() != null) {
      int sequence = sequenceOf(stops, vehicle.stopId());
      if (sequence > 0) {
        // Incoming or stopped: the train has not left it yet.
        return vehicle.status() == VehicleStatus.DEPARTED_FROM ? sequence + 1 : sequence;
      }
    }
    if (update != null) {
      for (TripUpdate.StopTimeUpdate stop : update.stops()) {
        int sequence = sequenceOf(stops, stop.stopId());
        if (sequence > 0) {
          return sequence;
        }
      }
    }
    return 0;
  }

  private static Integer upcomingDelay(List<ScheduledStop> stops, int current, TripUpdate update) {
    if (update == null) {
      return null;
    }
    for (TripUpdate.StopTimeUpdate stop : update.stops()) {
      if (sequenceOf(stops, stop.stopId()) >= current) {
        Integer delay = stop.arrivalDelay() != null ? stop.arrivalDelay() : stop.departureDelay();
        if (delay != null) {
          return delay;
        }
      }
    }
    return update.delaySeconds();
  }

  /** Delay predicted for this stop, or the trip-level delay. */
  private static Integer delayAt(String stopId, TripUpdate update) {
    if (update == null) {
      return null;
    }
    for (TripUpdate.StopTimeUpdate stop : update.stops()) {
      if (stopId.equals(stop.stopId())) {
        Integer delay = stop.arrivalDelay() != null ? stop.arrivalDelay() : stop.departureDelay();
        if (delay != null) {
          return delay;
        }
      }
    }
    return update.delaySeconds();
  }

  private static boolean isPastByTime(ScheduledStop stop, Instant now, Integer delay) {
    Instant leaves = stop.departureAt() != null ? stop.departureAt() : stop.arrivalAt();
    return leaves != null && plus(leaves, delay).isBefore(now);
  }

  private static int sequenceOf(List<ScheduledStop> stops, String stopId) {
    for (ScheduledStop stop : stops) {
      if (stop.stopId().equals(stopId)) {
        return stop.sequence();
      }
    }
    return 0;
  }

  private static Instant plus(Instant instant, Integer delaySeconds) {
    return instant == null || delaySeconds == null ? instant : instant.plusSeconds(delaySeconds);
  }
}
