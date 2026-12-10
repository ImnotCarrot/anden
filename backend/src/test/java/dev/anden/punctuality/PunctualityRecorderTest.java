package dev.anden.punctuality;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;

import dev.anden.gtfs.realtime.VehiclePosition.VehicleStatus;
import dev.anden.live.LiveState;
import dev.anden.live.LiveStateUpdated;
import dev.anden.live.LiveTrain;
import dev.anden.punctuality.Observation.Evidence;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

class PunctualityRecorderTest {

  static final Instant NOW = Instant.parse("2026-12-10T10:33:30Z");
  static final Instant POSITION_AT = NOW.minusSeconds(8);
  static final Instant DEPARTURE = Instant.parse("2026-12-10T10:30:00Z");
  static final LocalDate DAY = LocalDate.of(2026, 12, 10);

  static LiveTrain train(String tripId, VehicleStatus status, Integer delay) {
    return new LiveTrain(
        tripId,
        "10",
        "10T0018C5",
        "C5",
        "FECB00",
        "FFFFFF",
        "Móstoles-El Soto",
        "19624",
        "C5-19624",
        40.4,
        -3.69,
        status,
        "18000",
        "Madrid-Atocha Cercanías",
        DEPARTURE,
        delay,
        delay == null ? null : DEPARTURE.plusSeconds(delay),
        false,
        POSITION_AT,
        DAY,
        12);
  }

  static LiveState state(LiveTrain... trains) {
    return new LiveState(NOW, POSITION_AT, List.of(trains));
  }

  @Test
  void observesEachTrainAtTheStopOfItsPosition() {
    List<Observation> observations =
        PunctualityRecorder.observations(
            state(
                train("A", VehicleStatus.INCOMING_AT, 0),
                train("B", VehicleStatus.STOPPED_AT, 60),
                train("C", VehicleStatus.DEPARTED_FROM, -60)));

    assertThat(observations)
        .extracting(Observation::tripId, Observation::delaySeconds, Observation::evidence)
        .containsExactly(
            tuple("A", 0, Evidence.INCOMING),
            tuple("B", 60, Evidence.STOPPED),
            tuple("C", -60, Evidence.DEPARTED));
    assertThat(observations.getFirst())
        .isEqualTo(
            new Observation(
                DAY,
                "A",
                12,
                "18000",
                "10",
                "10T0018C5",
                "C5",
                DEPARTURE,
                0,
                Evidence.INCOMING,
                POSITION_AT));
  }

  @Test
  void skipsTrainsThatTellNothing() {
    LiveTrain canceled = train("canceled", VehicleStatus.STOPPED_AT, 0);
    canceled =
        new LiveTrain(
            canceled.tripId(),
            canceled.nucleoId(),
            canceled.routeId(),
            canceled.line(),
            canceled.color(),
            canceled.textColor(),
            canceled.destination(),
            canceled.vehicleId(),
            canceled.label(),
            canceled.latitude(),
            canceled.longitude(),
            canceled.status(),
            canceled.stopId(),
            canceled.stopName(),
            canceled.scheduledAt(),
            canceled.delaySeconds(),
            canceled.expectedAt(),
            true,
            canceled.positionAt(),
            canceled.serviceDate(),
            canceled.stopSequence());
    LiveTrain unscheduled =
        new LiveTrain(
            "unscheduled",
            "10",
            null,
            null,
            null,
            null,
            null,
            "1",
            null,
            40.4,
            -3.69,
            VehicleStatus.STOPPED_AT,
            "18000",
            null,
            null,
            60,
            null,
            false,
            POSITION_AT,
            null,
            null);

    assertThat(
            PunctualityRecorder.observations(
                state(canceled, unscheduled, train("no-delay", VehicleStatus.STOPPED_AT, null))))
        .isEmpty();
  }

  @Test
  void countsWhatIsWrittenAndSurvivesADatabaseError() {
    ObservationStore store = mock(ObservationStore.class);
    SimpleMeterRegistry meters = new SimpleMeterRegistry();
    PunctualityRecorder recorder = new PunctualityRecorder(store, meters);
    LiveStateUpdated event = new LiveStateUpdated(state(train("A", VehicleStatus.STOPPED_AT, 0)));

    given(store.upsert(anyCollection())).willReturn(1);
    recorder.onLiveState(event);
    given(store.upsert(anyCollection())).willThrow(new IllegalStateException("database down"));
    recorder.onLiveState(event);

    assertThat(meters.counter("anden.punctuality.observations").count()).isEqualTo(1);
    assertThat(meters.counter("anden.punctuality.failures").count()).isEqualTo(1);
  }
}
