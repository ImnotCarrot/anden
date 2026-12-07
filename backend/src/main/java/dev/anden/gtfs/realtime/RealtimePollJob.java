package dev.anden.gtfs.realtime;

import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Ticks every second; {@link RealtimeFeeds#poll()} decides which feeds are due, so the actual
 * reading pace is the 30 s interval (or the backoff), not the tick.
 */
@Component
@ConditionalOnBooleanProperty(name = "anden.realtime.polling", matchIfMissing = true)
class RealtimePollJob {

  private final RealtimeFeeds feeds;

  RealtimePollJob(RealtimeFeeds feeds) {
    this.feeds = feeds;
  }

  @Scheduled(fixedDelay = 1_000)
  void tick() {
    feeds.poll();
  }
}
