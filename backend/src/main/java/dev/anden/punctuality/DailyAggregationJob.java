package dev.anden.punctuality;

import java.time.Clock;
import java.time.LocalDate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Every night at {@code anden.punctuality.cron}, once the last trains of the day before have
 * finished, aggregates every day still pending and drops the detail past the retention. Also runs
 * at startup, so nights the server was down are caught up.
 */
@Component
class DailyAggregationJob {

  private static final Logger log = LoggerFactory.getLogger(DailyAggregationJob.class);

  private final DailyAggregator aggregator;
  private final PunctualityProperties properties;
  private final Clock clock;

  DailyAggregationJob(DailyAggregator aggregator, PunctualityProperties properties, Clock clock) {
    this.aggregator = aggregator;
    this.properties = properties;
    this.clock = clock;
  }

  @EventListener(ApplicationReadyEvent.class)
  void onStartup() {
    if (properties.aggregateOnStartup()) {
      Thread.ofVirtual().name("punctuality-startup").start(this::run);
    }
  }

  @Scheduled(
      cron = "${anden.punctuality.cron:0 30 4 * * *}",
      zone = "${anden.zone-id:Europe/Madrid}")
  void nightly() {
    run();
  }

  void run() {
    LocalDate today = LocalDate.now(clock);
    try {
      for (LocalDate day : aggregator.pending(today)) {
        aggregator.aggregate(day);
      }
      aggregator.dropOlderThan(today, properties.retentionDays());
    } catch (RuntimeException e) {
      // Nothing is lost: the detail stays until it is aggregated, and the next run retries.
      log.error("Punctuality aggregation failed", e);
    }
  }
}
