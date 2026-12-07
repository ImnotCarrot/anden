package dev.anden.gtfs.statics;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Triggers {@link ScheduleRefresher}: every day at {@code anden.gtfs.cron} (after Renfe publishes
 * the new file, around 04:00) and once at startup so a fresh database is usable without waiting.
 */
@Component
class ScheduleRefreshJob {

  private static final Logger log = LoggerFactory.getLogger(ScheduleRefreshJob.class);

  private final ScheduleRefresher refresher;
  private final GtfsProperties properties;

  ScheduleRefreshJob(ScheduleRefresher refresher, GtfsProperties properties) {
    this.refresher = refresher;
    this.properties = properties;
  }

  @EventListener(ApplicationReadyEvent.class)
  void onStartup() {
    if (properties.importOnStartup()) {
      Thread.ofVirtual().name("gtfs-startup-import").start(this::run);
    }
  }

  @Scheduled(cron = "${anden.gtfs.cron:0 0 5 * * *}", zone = "${anden.zone-id:Europe/Madrid}")
  void daily() {
    run();
  }

  private void run() {
    try {
      refresher.refresh();
    } catch (RuntimeException e) {
      // The previous schedule stays in place; the next run retries.
      log.error("GTFS schedule refresh failed", e);
    }
  }
}
