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
import dev.anden.gtfs.realtime.VehiclePosition;
import dev.anden.gtfs.realtime.VehiclePosition.VehicleStatus;
import dev.anden.gtfs.statics.ScheduleCatalog;
import dev.anden.gtfs.statics.ScheduleCatalog.ScheduledDeparture;
import dev.anden.gtfs.statics.ScheduleCatalog.ScheduledStop;
import dev.anden.gtfs.statics.ScheduleCatalog.TripSchedule;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

class TripServiceTest {

  private static final Instant NOW = Instant.parse("2026-12-08T21:20:00Z");
  private static final LocalDate DAY = LocalDate.of(2026, 12, 8);
  private static final String TRIP = "4141M84929C2";

  private final ScheduleCatalog catalog = mock(ScheduleCatalog.class);
  private final RealtimeFeeds realtime = mock(RealtimeFeeds.class);
  private final TripService service =
      new TripService(catalog, realtime, Clock.fixed(NOW, ZoneId.of("Europe/Madrid")));

  /** Three stops of the C2 from the mini fixture; the train is due at Lorca-Sutullena. */
  private static TripSchedule c2() {
    return new TripSchedule(
        TRIP,
        DAY,
        "41T0027C2",
        "41",
        "C2",
        "E93CAC",
        "FFFFFF",
        "Águilas",
        List.of(
            stop(4, "06005", "Lorca-San Diego", "21:08", "21:08"),
            stop(5, "06006", "Lorca-Sutullena", "21:17", "21:30"),
            stop(6, "06007", "Puerto Lumbreras", "21:47", "21:47")));
  }

  private static ScheduledStop stop(
      int sequence, String id, String name, String arrival, String departure) {
    return new ScheduledStop(sequence, id, name, at(arrival), at(departure));
  }

  private static Instant at(String utcTime) {
    return Instant.parse("2026-12-08T" + utcTime + ":00Z");
  }

  private void realtime(List<VehiclePosition> vehicles, TripUpdate... updates) {
    Map<String, TripUpdate> byTrip =
        Arrays.stream(updates).collect(Collectors.toMap(TripUpdate::tripId, u -> u));
    given(realtime.snapshot())
        .willReturn(new RealtimeSnapshot(NOW, Map.of(), vehicles, byTrip, List.of()));
  }

  private static VehiclePosition incomingTo(String stopId) {
    return new VehiclePosition(
        TRIP, "84929", "C2-84929", 37.67, -1.69, VehicleStatus.INCOMING_AT, stopId, NOW);
  }

  private static TripUpdate delayed(String tripId, int seconds) {
    return new TripUpdate(
        tripId,
        false,
        seconds,
        List.of(new TripUpdate.StopTimeUpdate("06006", null, seconds, null, null, null, false)),
        null);
  }

  @Test
  void carriesTheDelayToTheStopsAheadAndMarksThePassedOnes() {
    given(catalog.trip(TRIP, DAY)).willReturn(Optional.of(c2()));
    realtime(List.of(incomingTo("06006")), delayed(TRIP, 420));

    TripView trip = service.trip(TRIP).orElseThrow();

    assertThat(trip.realtime()).isTrue();
    assertThat(trip.canceled()).isFalse();
    assertThat(trip.vehicle().stopId()).isEqualTo("06006");
    assertThat(trip.destination()).isEqualTo("Águilas");
    assertThat(trip.stops())
        .extracting(
            TripView.Stop::stopId,
            TripView.Stop::passed,
            TripView.Stop::delaySeconds,
            TripView.Stop::expectedArrival,
            TripView.Stop::expectedDeparture)
        .containsExactly(
            tuple("06005", true, null, at("21:08"), at("21:08")),
            tuple("06006", false, 420, at("21:24"), at("21:37")),
            tuple("06007", false, 420, at("21:54"), at("21:54")));
  }

  @Test
  void aStopTheTrainHasLeftIsPassed() {
    given(catalog.trip(TRIP, DAY)).willReturn(Optional.of(c2()));
    var departed =
        new VehiclePosition(
            TRIP, "84929", "C2-84929", 37.67, -1.69, VehicleStatus.DEPARTED_FROM, "06006", NOW);
    realtime(List.of(departed), delayed(TRIP, 420));

    TripView trip = service.trip(TRIP).orElseThrow();

    assertThat(trip.stops())
        .extracting(TripView.Stop::stopId, TripView.Stop::passed, TripView.Stop::delaySeconds)
        .containsExactly(
            tuple("06005", true, null), tuple("06006", true, null), tuple("06007", false, 420));
  }

  @Test
  void usesTheTripUpdateWhenTheTrainHasNoPosition() {
    given(catalog.trip(TRIP, DAY)).willReturn(Optional.of(c2()));
    realtime(List.of(), delayed(TRIP, 60));

    TripView trip = service.trip(TRIP).orElseThrow();

    assertThat(trip.vehicle()).isNull();
    assertThat(trip.stops()).extracting(TripView.Stop::passed).containsExactly(true, false, false);
  }

  @Test
  void fallsBackToTheClockWithoutRealtimeData() {
    given(catalog.trip(TRIP, DAY)).willReturn(Optional.of(c2()));
    realtime(List.of());

    TripView trip = service.trip(TRIP).orElseThrow();

    assertThat(trip.realtime()).isFalse();
    // 21:20: Lorca-San Diego (21:08) is behind, Lorca-Sutullena (dep. 21:30) is not.
    assertThat(trip.stops()).extracting(TripView.Stop::passed).containsExactly(true, false, false);
    assertThat(trip.stops()).extracting(TripView.Stop::delaySeconds).containsOnlyNulls();
  }

  @Test
  void marksCancelledTripsWithoutDelays() {
    given(catalog.trip(TRIP, DAY)).willReturn(Optional.of(c2()));
    realtime(List.of(), new TripUpdate(TRIP, true, null, List.of(), null));

    TripView trip = service.trip(TRIP).orElseThrow();

    assertThat(trip.canceled()).isTrue();
    assertThat(trip.stops()).extracting(TripView.Stop::delaySeconds).containsOnlyNulls();
    assertThat(trip.stops()).extracting(TripView.Stop::passed).containsOnly(false);
  }

  @Test
  void unknownTripsAreEmpty() {
    given(catalog.trip("nope", DAY)).willReturn(Optional.empty());

    assertThat(service.trip("nope")).isEmpty();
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
        List.of(),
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
