package dev.anden.live;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;

import dev.anden.gtfs.realtime.FeedKind;
import dev.anden.gtfs.realtime.FeedStatus;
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
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class LiveServiceTest {

  static final Instant NOW = Instant.parse("2026-12-08T21:10:00Z");
  static final Instant POSITIONS_AT = NOW.minusSeconds(5);
  static final Instant SCHEDULED_ARRIVAL = Instant.parse("2026-12-08T21:17:00Z");
  static final Instant SCHEDULED_DEPARTURE = Instant.parse("2026-12-08T21:30:00Z");

  private final ScheduleCatalog catalog = mock(ScheduleCatalog.class);
  private final List<Object> events = new ArrayList<>();
  private final LiveService service =
      new LiveService(catalog, Clock.fixed(NOW, ZoneId.of("Europe/Madrid")), events::add);

  static VehiclePosition vehicle(String tripId, String stopId, VehicleStatus status) {
    return new VehiclePosition(
        tripId, "84929", "C2-84929", 37.67, -1.69, status, stopId, POSITIONS_AT);
  }

  static RealtimeSnapshot snapshot(
      List<VehiclePosition> vehicles, Map<String, TripUpdate> updates) {
    Map<FeedKind, FeedStatus> feeds = new java.util.EnumMap<>(FeedKind.class);
    for (FeedKind kind : FeedKind.values()) {
      feeds.put(kind, new FeedStatus(kind, POSITIONS_AT, NOW, NOW, 0, null, vehicles.size()));
    }
    return new RealtimeSnapshot(NOW, feeds, vehicles, updates, List.of());
  }

  static TripContext lorca() {
    return new TripContext(
        LocalDate.of(2026, 12, 8),
        "41T0027C2",
        "41",
        "C2",
        "E93CAC",
        "FFFFFF",
        "Águilas",
        "Lorca-Sutullena",
        SCHEDULED_ARRIVAL,
        SCHEDULED_DEPARTURE,
        5);
  }

  @Test
  void joinsPositionsWithTheScheduleAndTheDelay() {
    var incoming = vehicle("4141M84929C2", "06006", VehicleStatus.INCOMING_AT);
    given(catalog.tripContexts(anyCollection(), any()))
        .willReturn(Map.of(new TripStop("4141M84929C2", "06006"), lorca()));
    var update =
        new TripUpdate(
            "4141M84929C2",
            false,
            300,
            List.of(new TripUpdate.StopTimeUpdate("06006", null, 420, null, null, null, false)),
            null);

    service.onSnapshot(
        new RealtimeSnapshotUpdated(snapshot(List.of(incoming), Map.of("4141M84929C2", update))));

    LiveState state = service.current();
    assertThat(state.takenAt()).isEqualTo(NOW);
    assertThat(state.positionsAt()).isEqualTo(POSITIONS_AT);
    assertThat(state.trains())
        .containsExactly(
            new LiveTrain(
                "4141M84929C2",
                "41",
                "41T0027C2",
                "C2",
                "E93CAC",
                "FFFFFF",
                "Águilas",
                "84929",
                "C2-84929",
                37.67,
                -1.69,
                VehicleStatus.INCOMING_AT,
                "06006",
                "Lorca-Sutullena",
                SCHEDULED_ARRIVAL,
                420,
                SCHEDULED_ARRIVAL.plusSeconds(420),
                false,
                POSITIONS_AT,
                LocalDate.of(2026, 12, 8),
                5));
    assertThat(events).containsExactly(new LiveStateUpdated(state));
  }

  @Test
  void usesTheDepartureWhenStoppedAndTheTripDelayWithoutAStopPrediction() {
    given(catalog.tripContexts(anyCollection(), any()))
        .willReturn(Map.of(new TripStop("4141M84929C2", "06006"), lorca()));
    var update = new TripUpdate("4141M84929C2", false, 60, List.of(), null);

    LiveState state =
        service.build(
            snapshot(
                List.of(vehicle("4141M84929C2", "06006", VehicleStatus.STOPPED_AT)),
                Map.of("4141M84929C2", update)));

    LiveTrain train = state.trains().getFirst();
    assertThat(train.scheduledAt()).isEqualTo(SCHEDULED_DEPARTURE);
    assertThat(train.delaySeconds()).isEqualTo(60);
    assertThat(train.expectedAt()).isEqualTo(SCHEDULED_DEPARTURE.plusSeconds(60));
  }

  @Test
  void usesTheDepartureOnceTheTrainHasLeft() {
    given(catalog.tripContexts(anyCollection(), any()))
        .willReturn(Map.of(new TripStop("4141M84929C2", "06006"), lorca()));
    var update = new TripUpdate("4141M84929C2", false, 120, List.of(), null);

    LiveState state =
        service.build(
            snapshot(
                List.of(vehicle("4141M84929C2", "06006", VehicleStatus.DEPARTED_FROM)),
                Map.of("4141M84929C2", update)));

    LiveTrain train = state.trains().getFirst();
    assertThat(train.scheduledAt()).isEqualTo(SCHEDULED_DEPARTURE);
    assertThat(train.expectedAt()).isEqualTo(SCHEDULED_DEPARTURE.plusSeconds(120));
  }

  @Test
  void keepsTrainsMissingFromTheScheduleWithTheirNucleo() {
    given(catalog.tripContexts(anyCollection(), any())).willReturn(Map.of());

    LiveState state =
        service.build(
            snapshot(
                List.of(
                    vehicle("4141M84929C2", "06006", VehicleStatus.DEPARTED_FROM),
                    vehicle("1040L19799C1", "18000", VehicleStatus.DEPARTED_FROM)),
                Map.of(
                    "1040L19799C1", new TripUpdate("1040L19799C1", true, null, List.of(), null))));

    assertThat(state.trains())
        .extracting(LiveTrain::tripId, LiveTrain::nucleoId, LiveTrain::line, LiveTrain::canceled)
        .containsExactly(
            org.assertj.core.groups.Tuple.tuple("1040L19799C1", "10", null, true),
            org.assertj.core.groups.Tuple.tuple("4141M84929C2", "41", null, false));
    assertThat(state.trains().getLast().delaySeconds()).isNull();
    assertThat(state.trains().getLast().expectedAt()).isNull();
    assertThat(state.trains("10")).extracting(LiveTrain::tripId).containsExactly("1040L19799C1");
    assertThat(state.trains(null)).hasSize(2);
  }

  @Test
  void keepsThePreviousStateWhenTheScheduleCannotBeRead() {
    given(catalog.tripContexts(anyCollection(), any()))
        .willThrow(new IllegalStateException("database down"));

    service.onSnapshot(
        new RealtimeSnapshotUpdated(
            snapshot(
                List.of(vehicle("4141M84929C2", "06006", VehicleStatus.DEPARTED_FROM)), Map.of())));

    assertThat(service.current().trains()).isEmpty();
    assertThat(events).isEmpty();
  }
}
