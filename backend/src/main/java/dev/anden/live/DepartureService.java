package dev.anden.live;

import dev.anden.gtfs.realtime.RealtimeFeeds;
import dev.anden.gtfs.realtime.RealtimeSnapshot;
import dev.anden.gtfs.realtime.TripUpdate;
import dev.anden.gtfs.statics.ScheduleCatalog;
import dev.anden.gtfs.statics.ScheduleCatalog.ScheduledDeparture;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Service;

/**
 * A stop's departures, with the delays and cancellations of the realtime feed.
 *
 * <p>Renfe only predicts the next stop of each train (plus a trip-level delay), so a stop without
 * its own prediction gets the trip-level delay.
 */
@Service
public class DepartureService {

  /** Departures are looked up this far back, so late trains still show. */
  private static final Duration LOOK_BACK = Duration.ofHours(2);

  private static final Duration LOOK_AHEAD = Duration.ofHours(3);

  private final ScheduleCatalog catalog;
  private final RealtimeFeeds realtime;
  private final Clock clock;

  DepartureService(ScheduleCatalog catalog, RealtimeFeeds realtime, Clock clock) {
    this.catalog = catalog;
    this.realtime = realtime;
    this.clock = clock;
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
      Instant expected = delay == null ? d.departureAt() : d.departureAt().plusSeconds(delay);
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
}
