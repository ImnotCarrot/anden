package dev.anden.gtfs.realtime;

import com.google.transit.realtime.GtfsRealtime.FeedMessage;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.time.Instant;

/**
 * Real Renfe feeds recorded on 2026-12-07 at 18:03 (Madrid) in {@code src/test/resources/gtfsrt}.
 */
final class Fixtures {

  /** Header timestamps of the recorded feeds. */
  static final Instant VEHICLES_AT = Instant.parse("2026-12-07T17:03:44Z");

  static final Instant TRIP_UPDATES_AT = Instant.parse("2026-12-07T17:03:44Z");
  static final Instant ALERTS_AT = Instant.parse("2026-12-07T17:03:46Z");

  private Fixtures() {}

  static byte[] bytes(FeedKind kind) {
    try (InputStream in = Fixtures.class.getResourceAsStream("/gtfsrt/" + kind.path())) {
      return in.readAllBytes();
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }

  static FeedMessage message(FeedKind kind) {
    try {
      return FeedMessage.parseFrom(bytes(kind));
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }
}
