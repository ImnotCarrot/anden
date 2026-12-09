package dev.anden.gtfs.statics;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.locks.ReentrantLock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;

/**
 * Keeps the schedule tables current: fetches the feed (conditionally) and imports it unless the
 * same feed version is already loaded for today's window.
 */
@Service
public class ScheduleRefresher {

  private static final Logger log = LoggerFactory.getLogger(ScheduleRefresher.class);

  private final GtfsFeedClient client;
  private final GtfsScheduleImporter importer;
  private final JdbcClient jdbc;
  private final Clock clock;
  private final Timer timer;
  private final Counter failures;
  private final ReentrantLock lock = new ReentrantLock();

  ScheduleRefresher(
      GtfsFeedClient client,
      GtfsScheduleImporter importer,
      JdbcClient jdbc,
      Clock clock,
      MeterRegistry meters) {
    this.client = client;
    this.importer = importer;
    this.jdbc = jdbc;
    this.clock = clock;
    this.timer =
        Timer.builder("anden.gtfs.import")
            .description("Time to import the GTFS schedule window")
            .register(meters);
    this.failures =
        Counter.builder("anden.gtfs.import.failures")
            .description("Schedule refreshes that failed; the previous schedule stays in place")
            .register(meters);
  }

  /**
   * Refreshes the schedule if needed. Runs at most once at a time: a call while another refresh is
   * in progress returns immediately.
   *
   * @return the import result, or empty if nothing had to be imported
   */
  public Optional<ImportResult> refresh() {
    if (!lock.tryLock()) {
      log.info("GTFS refresh already in progress, skipping");
      return Optional.empty();
    }
    try {
      ScheduleWindow window = ScheduleWindow.around(LocalDate.now(clock));
      GtfsFeed feed = client.fetch();
      Optional<LoadedImport> loaded = lastImport();
      if (loaded.isPresent() && loaded.get().covers(feed, window)) {
        log.info("GTFS schedule already loaded for {}..{}", window.start(), window.end());
        return Optional.empty();
      }
      return Optional.of(timer.record(() -> importer.importFeed(feed, window)));
    } catch (RuntimeException e) {
      failures.increment();
      throw e;
    } finally {
      lock.unlock();
    }
  }

  private Optional<LoadedImport> lastImport() {
    return jdbc.sql("SELECT etag, window_start FROM feed_import ORDER BY import_id DESC LIMIT 1")
        .query(LoadedImport.class)
        .optional();
  }

  record LoadedImport(String etag, LocalDate windowStart) {
    boolean covers(GtfsFeed feed, ScheduleWindow window) {
      return feed.etag() != null
          && Objects.equals(etag, feed.etag())
          && window.start().equals(windowStart);
    }
  }
}
