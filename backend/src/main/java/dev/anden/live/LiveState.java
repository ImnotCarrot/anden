package dev.anden.live;

import java.time.Instant;
import java.util.List;

/**
 * Every train in service at one moment, immutable.
 *
 * @param takenAt when the realtime snapshot behind this state was built
 * @param positionsAt header timestamp of the vehicle positions feed (when Renfe produced it); null
 *     before the first read
 */
public record LiveState(Instant takenAt, Instant positionsAt, List<LiveTrain> trains) {

  public LiveState {
    trains = List.copyOf(trains);
  }

  static LiveState empty(Instant at) {
    return new LiveState(at, null, List.of());
  }

  /** The trains of one núcleo, or all of them when {@code nucleoId} is null. */
  public List<LiveTrain> trains(String nucleoId) {
    return nucleoId == null
        ? trains
        : trains.stream().filter(t -> t.nucleoId().equals(nucleoId)).toList();
  }
}
