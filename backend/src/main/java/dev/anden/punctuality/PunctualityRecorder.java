package dev.anden.punctuality;

import dev.anden.gtfs.realtime.VehiclePosition.VehicleStatus;
import dev.anden.live.LiveState;
import dev.anden.live.LiveStateUpdated;
import dev.anden.live.LiveTrain;
import dev.anden.punctuality.Observation.Evidence;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Turns every live state into observations: for each train with a schedule and a delay, the delay
 * at the stop its position refers to. The store keeps the best one per train and stop.
 */
@Component
class PunctualityRecorder {

  private static final Logger log = LoggerFactory.getLogger(PunctualityRecorder.class);

  private final ObservationStore store;
  private final Counter written;
  private final Counter failures;

  PunctualityRecorder(ObservationStore store, MeterRegistry meters) {
    this.store = store;
    this.written =
        Counter.builder("anden.punctuality.observations")
            .description("Observations inserted or improved")
            .register(meters);
    this.failures =
        Counter.builder("anden.punctuality.failures")
            .description("Live states whose observations could not be written")
            .register(meters);
  }

  @EventListener
  void onLiveState(LiveStateUpdated event) {
    try {
      written.increment(store.upsert(observations(event.state())));
    } catch (RuntimeException e) {
      // The next state brings the same trains again: only what happened in between is lost.
      failures.increment();
      log.error("Cannot record the punctuality observations", e);
    }
  }

  static List<Observation> observations(LiveState state) {
    List<Observation> observations = new ArrayList<>();
    for (LiveTrain train : state.trains()) {
      // Cancelled trains, trains without a delay or outside the schedule tell nothing.
      if (train.canceled()
          || train.delaySeconds() == null
          || train.serviceDate() == null
          || train.stopSequence() == null
          || train.scheduledAt() == null
          || train.line() == null) {
        continue;
      }
      observations.add(
          new Observation(
              train.serviceDate(),
              train.tripId(),
              train.stopSequence(),
              train.stopId(),
              train.nucleoId(),
              train.routeId(),
              train.line(),
              train.scheduledAt(),
              train.delaySeconds(),
              evidence(train.status()),
              train.positionAt() != null ? train.positionAt() : state.takenAt()));
    }
    return observations;
  }

  private static Evidence evidence(VehicleStatus status) {
    return switch (status) {
      case INCOMING_AT -> Evidence.INCOMING;
      case STOPPED_AT -> Evidence.STOPPED;
      case DEPARTED_FROM -> Evidence.DEPARTED;
    };
  }
}
