package dev.anden.alerts;

import dev.anden.gtfs.realtime.FeedKind;
import dev.anden.gtfs.realtime.RealtimeSnapshot;
import dev.anden.gtfs.realtime.RealtimeSnapshotUpdated;
import dev.anden.gtfs.realtime.ServiceAlert;
import dev.anden.gtfs.statics.ScheduleCatalog;
import dev.anden.gtfs.statics.ScheduleCatalog.Route;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;

/**
 * Keeps Renfe's incident notices resolved against the schedule, rebuilt on every realtime snapshot
 * with new data, and answers which ones are active for a núcleo, a stop or a route.
 */
@Service
public class AlertService {

  private static final Logger log = LoggerFactory.getLogger(AlertService.class);

  /**
   * Renfe's route ids: núcleo, "T", four digits and the line's short name ({@code 10T0017C5}). All
   * 281 routes of the schedule follow it (docs/DATA_SOURCES.md); it names routes the schedule
   * lacks.
   */
  private static final Pattern ROUTE_ID = Pattern.compile("(\\d{2})T\\d{4}(.+)");

  private static final Comparator<ActiveAlert> NEWEST_FIRST =
      Comparator.comparing(
              ActiveAlert::latestStart, Comparator.nullsLast(Comparator.reverseOrder()))
          .thenComparing(ActiveAlert::id);

  private static final Comparator<ActiveAlert.Line> LINE_ORDER =
      Comparator.comparing(ActiveAlert.Line::nucleoId)
          .thenComparingInt(line -> line.name().length())
          .thenComparing(ActiveAlert.Line::name);

  private final ScheduleCatalog catalog;
  private final AtomicReference<AlertBoard> current = new AtomicReference<>(AlertBoard.empty());

  AlertService(ScheduleCatalog catalog) {
    this.catalog = catalog;
  }

  /** Every notice of the last read, active or not yet. Never null. */
  public AlertBoard current() {
    return current.get();
  }

  /**
   * Notices active at {@code now}, newest first. Each filter may be null; a notice must match all
   * the given ones. A stop matches the notices tied to it and to any route that calls there.
   */
  public List<ActiveAlert> active(Instant now, String nucleoId, String stopId, String routeId) {
    Set<String> routesAtStop = stopId == null ? Set.of() : catalog.routeIdsAt(stopId);
    return current.get().alerts().stream()
        .filter(a -> a.isActiveAt(now))
        .filter(a -> nucleoId == null || a.concernsNucleo(nucleoId))
        .filter(a -> stopId == null || a.concernsStop(stopId, routesAtStop))
        .filter(a -> routeId == null || a.concernsRoute(routeId))
        .toList();
  }

  @EventListener
  void onSnapshot(RealtimeSnapshotUpdated event) {
    try {
      current.set(build(event.snapshot()));
    } catch (RuntimeException e) {
      // Keep serving the previous notices; the next snapshot retries.
      log.error("Cannot resolve the alerts", e);
    }
  }

  AlertBoard build(RealtimeSnapshot snapshot) {
    Map<String, Route> routes =
        catalog.routes(null).stream().collect(Collectors.toMap(Route::id, Function.identity()));
    Map<String, ScheduleCatalog.Stop> stops =
        catalog.stops(null).stream()
            .collect(Collectors.toMap(ScheduleCatalog.Stop::id, Function.identity()));

    List<ActiveAlert> alerts = new ArrayList<>();
    for (ServiceAlert alert : mergeById(snapshot.alerts())) {
      alerts.add(resolve(alert, routes, stops));
    }
    alerts.sort(NEWEST_FIRST);
    return new AlertBoard(snapshot.status(FeedKind.ALERTS).feedTimestamp(), alerts);
  }

  /**
   * Renfe sometimes publishes the same notice twice with different routes (observed on 2026-12-09);
   * the copies are joined into one with every route and stop.
   */
  private static List<ServiceAlert> mergeById(List<ServiceAlert> alerts) {
    Map<String, ServiceAlert> byId = new LinkedHashMap<>();
    for (ServiceAlert alert : alerts) {
      byId.merge(
          alert.id(),
          alert,
          (first, copy) ->
              new ServiceAlert(
                  first.id(),
                  first.activePeriods(),
                  union(first.routeIds(), copy.routeIds()),
                  union(first.stopIds(), copy.stopIds()),
                  first.cause(),
                  first.effect(),
                  first.header(),
                  first.description()));
    }
    return List.copyOf(byId.values());
  }

  private static List<String> union(List<String> a, List<String> b) {
    Set<String> all = new LinkedHashSet<>(a);
    all.addAll(b);
    return List.copyOf(all);
  }

  private static ActiveAlert resolve(
      ServiceAlert alert, Map<String, Route> routes, Map<String, ScheduleCatalog.Stop> stops) {
    Set<String> nucleos = new TreeSet<>();

    Map<String, LineBuilder> lines = new LinkedHashMap<>();
    for (String routeId : alert.routeIds()) {
      LineBuilder line = lineOf(routeId, routes.get(routeId));
      if (line == null) {
        log.debug("Alert {} names an unrecognised route {}", alert.id(), routeId);
        continue;
      }
      lines.merge(line.key(), line, LineBuilder::add);
      nucleos.add(line.nucleoId);
    }

    List<ActiveAlert.Stop> alertStops = new ArrayList<>();
    for (String stopId : alert.stopIds()) {
      ScheduleCatalog.Stop stop = stops.get(stopId);
      List<String> stopNucleos = stop != null ? stop.nucleos() : List.of();
      alertStops.add(new ActiveAlert.Stop(stopId, stop != null ? stop.name() : null, stopNucleos));
      nucleos.addAll(stopNucleos);
    }

    return new ActiveAlert(
        alert.id(),
        alert.activePeriods(),
        alert.cause(),
        alert.effect(),
        alert.header(),
        alert.description(),
        List.copyOf(nucleos),
        lines.values().stream().map(LineBuilder::build).sorted(LINE_ORDER).toList(),
        alertStops);
  }

  /** From the schedule, or from the route id when the schedule lacks it; null if neither works. */
  private static LineBuilder lineOf(String routeId, Route route) {
    if (route != null) {
      return new LineBuilder(
          route.nucleoId(), route.shortName(), route.color(), route.textColor(), routeId);
    }
    Matcher m = ROUTE_ID.matcher(routeId);
    return m.matches() ? new LineBuilder(m.group(1), m.group(2), null, null, routeId) : null;
  }

  private static final class LineBuilder {
    private final String nucleoId;
    private final String name;
    private String color;
    private String textColor;
    private final List<String> routeIds = new ArrayList<>();

    LineBuilder(String nucleoId, String name, String color, String textColor, String routeId) {
      this.nucleoId = nucleoId;
      this.name = name;
      this.color = color;
      this.textColor = textColor;
      routeIds.add(routeId);
    }

    String key() {
      return nucleoId + "/" + name;
    }

    /** Joins another route of the same line, taking its colours if this one had none. */
    LineBuilder add(LineBuilder other) {
      routeIds.addAll(other.routeIds);
      if (color == null) {
        color = other.color;
        textColor = other.textColor;
      }
      return this;
    }

    ActiveAlert.Line build() {
      return new ActiveAlert.Line(nucleoId, name, color, textColor, routeIds);
    }
  }
}
