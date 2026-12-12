package dev.anden.live;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;

import dev.anden.gtfs.realtime.RealtimeFeeds;
import dev.anden.gtfs.realtime.RealtimeSnapshot;
import dev.anden.gtfs.realtime.TripUpdate;
import dev.anden.gtfs.statics.ScheduleCatalog;
import dev.anden.gtfs.statics.ScheduleCatalog.ScheduledDeparture;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

class DepartureServiceTest {

  private static final Instant NOW = Instant.parse("2026-12-08T21:20:00Z");
  private static final LocalDate DAY = LocalDate.of(2026, 12, 8);

  private final ScheduleCatalog catalog = mock(ScheduleCatalog.class);
  private final RealtimeFeeds realtime = mock(RealtimeFeeds.class);
  private final DepartureService service =
      new DepartureService(catalog, realtime, Clock.fixed(NOW, ZoneId.of("Europe/Madrid")));

  private static Instant at(String utcTime) {
    return Instant.parse("2026-12-08T" + utcTime + ":00Z");
  }

  private void realtime(TripUpdate... updates) {
    Map<String, TripUpdate> byTrip =
        Arrays.stream(updates).collect(Collectors.toMap(TripUpdate::tripId, u -> u));
    given(realtime.snapshot())
        .willReturn(new RealtimeSnapshot(NOW, Map.of(), List.of(), byTrip, List.of()));
  }

  @Test
  void ordersDeparturesByExpectedTimeAndDropsTheGoneOnes() {
    given(catalog.departures(eq("06006"), any(), any()))
        .willReturn(
            List.of(
                departure("A-left-on-time", "21:10"),
                departure("B-late-still-here", "21:10"),
                departure("C-late", "21:30"),
                departure("D-no-data", "21:40"),
                departure("E-cancelled-past", "21:15"),
                departure("F-cancelled", "21:50")));
    realtime(
        new TripUpdate("A-left-on-time", false, 0, List.of(), null),
        new TripUpdate("B-late-still-here", false, 900, List.of(), null),
        new TripUpdate("C-late", false, 900, List.of(), null),
        new TripUpdate("E-cancelled-past", true, null, List.of(), null),
        new TripUpdate("F-cancelled", true, null, List.of(), null));

    List<Departure> departures = service.departures("06006", 10);

    assertThat(departures)
        .extracting(
            Departure::tripId,
            Departure::delaySeconds,
            Departure::expectedAt,
            Departure::canceled,
            Departure::realtime)
        .containsExactly(
            tuple("B-late-still-here", 900, at("21:25"), false, true),
            tuple("D-no-data", null, at("21:40"), false, false),
            tuple("C-late", 900, at("21:45"), false, true),
            tuple("F-cancelled", null, at("21:50"), true, true));
    assertThat(service.departures("06006", 2)).hasSize(2);
  }

  private static ScheduledDeparture departure(String tripId, String time) {
    return new ScheduledDeparture(
        tripId, DAY, 5, at(time), "41T0027C2", "41", "C2", "E93CAC", "FFFFFF", "Águilas");
  }
}
