package dev.anden.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import org.junit.jupiter.api.Test;

class TimeConfigTest {

  static final ZoneId MADRID = ZoneId.of("Europe/Madrid");
  static final Instant NOW = Instant.parse("2026-12-10T12:00:00Z");

  @Test
  void usesTheSystemClockByDefault() {
    Clock system = Clock.fixed(NOW, MADRID);

    Clock clock = TimeConfig.clock(new AndenProperties(MADRID, null, "anden-test"), system);

    assertThat(clock).isSameAs(system);
  }

  @Test
  void startsAtTheGivenTimeAndRunsFromThere() {
    Instant start = Instant.parse("2026-12-10T09:28:00Z");
    MutableClock system = new MutableClock(NOW);

    Clock clock = TimeConfig.clock(new AndenProperties(MADRID, start, "anden-test"), system);
    assertThat(clock.instant()).isEqualTo(start);
    assertThat(clock.getZone()).isEqualTo(MADRID);

    system.advance(Duration.ofSeconds(30));
    assertThat(clock.instant()).isEqualTo(start.plusSeconds(30));
  }

  static final class MutableClock extends Clock {
    private Instant now;

    MutableClock(Instant now) {
      this.now = now;
    }

    void advance(Duration duration) {
      now = now.plus(duration);
    }

    @Override
    public ZoneId getZone() {
      return MADRID;
    }

    @Override
    public Clock withZone(ZoneId zone) {
      throw new UnsupportedOperationException();
    }

    @Override
    public Instant instant() {
      return now;
    }
  }
}
