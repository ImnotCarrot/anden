package dev.anden.api;

import dev.anden.live.LiveService;
import dev.anden.live.LiveState;
import dev.anden.live.LiveStateUpdated;
import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.http.MediaType;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/**
 * The open {@code /api/live/stream} connections. Each subscriber gets the current state when it
 * connects and then one {@code snapshot} event per new state, filtered by its núcleo. A comment is
 * sent every 15 s so proxies keep idle connections open and dead clients are noticed.
 */
@Component
class LiveStreams {

  static final String EVENT = "snapshot";

  private static final Logger log = LoggerFactory.getLogger(LiveStreams.class);

  /** Browsers reconnect on their own (EventSource), so connections are recycled now and then. */
  private static final Duration TIMEOUT = Duration.ofMinutes(30);

  private final LiveService live;
  private final List<Subscriber> subscribers = new CopyOnWriteArrayList<>();
  // A slow client must not delay the others: each send runs on its own virtual thread.
  private final ExecutorService senders = Executors.newVirtualThreadPerTaskExecutor();

  LiveStreams(LiveService live) {
    this.live = live;
  }

  SseEmitter subscribe(String nucleo) {
    SseEmitter emitter = new SseEmitter(TIMEOUT.toMillis());
    Subscriber subscriber = new Subscriber(emitter, nucleo);
    emitter.onCompletion(() -> subscribers.remove(subscriber));
    emitter.onTimeout(emitter::complete);
    emitter.onError(e -> subscribers.remove(subscriber));
    // Register first so no state published meanwhile is missed; offer() skips older states.
    subscribers.add(subscriber);
    subscriber.offer(live.current());
    return emitter;
  }

  int count() {
    return subscribers.size();
  }

  @EventListener
  void onLiveState(LiveStateUpdated event) {
    for (Subscriber subscriber : subscribers) {
      senders.execute(() -> subscriber.offer(event.state()));
    }
  }

  @Scheduled(fixedRate = 15_000)
  void heartbeat() {
    for (Subscriber subscriber : subscribers) {
      senders.execute(subscriber::ping);
    }
  }

  private final class Subscriber {
    private final SseEmitter emitter;
    private final String nucleo;
    private Instant lastSent;

    Subscriber(SseEmitter emitter, String nucleo) {
      this.emitter = emitter;
      this.nucleo = nucleo;
    }

    synchronized void offer(LiveState state) {
      if (lastSent != null && !state.takenAt().isAfter(lastSent)) {
        return;
      }
      lastSent = state.takenAt();
      send(
          SseEmitter.event()
              .name(EVENT)
              .id(String.valueOf(state.takenAt().toEpochMilli()))
              .data(LiveResponse.from(state, nucleo), MediaType.APPLICATION_JSON));
    }

    synchronized void ping() {
      send(SseEmitter.event().comment("ping"));
    }

    private void send(SseEmitter.SseEventBuilder event) {
      try {
        emitter.send(event);
      } catch (IOException | IllegalStateException e) {
        // The client went away; the emitter's callbacks remove it.
        log.debug("Dropping live subscriber: {}", e.toString());
        subscribers.remove(this);
        emitter.completeWithError(e);
      }
    }
  }
}
