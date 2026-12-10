package dev.anden.gtfs.statics;

import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;

/** Read-only view of the networks, routes and stops currently loaded. */
@Service
public class ScheduleCatalog {

  private final JdbcClient jdbc;

  ScheduleCatalog(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  /** All núcleos, with how many routes and served stops each has in the current window. */
  public List<Nucleo> nucleos() {
    return jdbc.sql(
            """
            SELECT n.nucleo_id AS id, n.name,
                   (SELECT count(*) FROM route r WHERE r.nucleo_id = n.nucleo_id) AS routes,
                   (SELECT count(*) FROM stop_nucleo s WHERE s.nucleo_id = n.nucleo_id) AS stops
            FROM nucleo n
            ORDER BY n.nucleo_id
            """)
        .query(Nucleo.class)
        .list();
  }

  public Optional<Nucleo> nucleo(String id) {
    return nucleos().stream().filter(n -> n.id().equals(id)).findFirst();
  }

  /** Routes of a núcleo, or of every núcleo when {@code nucleoId} is null. */
  public List<Route> routes(String nucleoId) {
    return jdbc.sql(
            """
            SELECT route_id AS id, nucleo_id, short_name, long_name, route_type AS type,
                   color, text_color
            FROM route
            WHERE CAST(:nucleo AS text) IS NULL OR nucleo_id = :nucleo
            ORDER BY nucleo_id, length(short_name), short_name, route_id
            """)
        .param("nucleo", nucleoId)
        .query(Route.class)
        .list();
  }

  /**
   * Stops served in the current window by a núcleo, or by any núcleo when {@code nucleoId} is null.
   * Each stop lists every núcleo that serves it.
   */
  public List<Stop> stops(String nucleoId) {
    return jdbc.sql(
            """
            SELECT s.stop_id AS id, s.name, s.lat, s.lon, s.wheelchair_boarding,
                   array_agg(sn.nucleo_id ORDER BY sn.nucleo_id) AS nucleos
            FROM stop s
            JOIN stop_nucleo sn USING (stop_id)
            WHERE CAST(:nucleo AS text) IS NULL
               OR s.stop_id IN (SELECT stop_id FROM stop_nucleo WHERE nucleo_id = :nucleo)
            GROUP BY s.stop_id
            ORDER BY s.name, s.stop_id
            """)
        .param("nucleo", nucleoId)
        .query((rs, n) ->
            new Stop(
                rs.getString("id"),
                rs.getString("name"),
                rs.getDouble("lat"),
                rs.getDouble("lon"),
                (Integer) rs.getObject("wheelchair_boarding"),
                List.of((String[]) rs.getArray("nucleos").getArray())))
        .list();
  }

  /**
   * Shapes drawn by the trips of a núcleo (or of every núcleo when {@code nucleoId} is null), with
   * the line that uses each one. A shape named {@code X_INV} is left out when {@code X} is also
   * used: in Renfe's feed it is the same track in the other direction (D-023).
   */
  public List<Shape> shapes(String nucleoId) {
    Map<String, Shape> shapes = new LinkedHashMap<>();
    jdbc.sql(
            """
            WITH used AS (
              SELECT DISTINCT ON (t.shape_id)
                     t.shape_id, r.nucleo_id, r.short_name, r.color, r.text_color
              FROM trip t
              JOIN route r USING (route_id)
              WHERE t.shape_id IS NOT NULL
                AND (CAST(:nucleo AS text) IS NULL OR r.nucleo_id = :nucleo)
              ORDER BY t.shape_id, r.route_id
            )
            SELECT u.shape_id, u.nucleo_id, u.short_name, u.color, u.text_color, p.lat, p.lon
            FROM used u
            JOIN shape_point p USING (shape_id)
            WHERE NOT EXISTS (SELECT 1 FROM used d WHERE u.shape_id = d.shape_id || '_INV')
            ORDER BY u.nucleo_id, length(u.short_name), u.short_name, u.shape_id, p.seq
            """)
        .param("nucleo", nucleoId)
        .query(rs -> {
          String id = rs.getString("shape_id");
          Shape shape = shapes.get(id);
          if (shape == null) {
            shape =
                new Shape(
                    id,
                    rs.getString("nucleo_id"),
                    rs.getString("short_name"),
                    rs.getString("color"),
                    rs.getString("text_color"),
                    new ArrayList<>());
            shapes.put(id, shape);
          }
          shape.points().add(new GeoPoint(rs.getDouble("lat"), rs.getDouble("lon")));
        });
    return shapes.values().stream().map(Shape::immutable).toList();
  }

  /**
   * Schedule context of trains seen in realtime: line, destination and the scheduled times at the
   * stop each train is at or heading to. Trips not in the current window are absent from the
   * result. When a trip id exists on several service dates, the one closest to {@code today} wins
   * (Renfe's service ids are single-day, so in practice there is only one).
   */
  public Map<TripStop, TripContext> tripContexts(Collection<TripStop> keys, LocalDate today) {
    if (keys.isEmpty()) {
      return Map.of();
    }
    // Ids are joined into one parameter: Spring expands array parameters into IN lists.
    String trips = keys.stream().map(TripStop::tripId).collect(Collectors.joining(SEPARATOR));
    String stops =
        keys.stream()
            .map(k -> k.stopId() == null ? "" : k.stopId())
            .collect(Collectors.joining(SEPARATOR));
    Map<TripStop, TripContext> contexts = new HashMap<>();
    jdbc.sql(
            """
            WITH req AS (
              SELECT DISTINCT r.trip_id, nullif(r.stop_id, '') AS stop_id
              FROM unnest(string_to_array(:trips, :sep), string_to_array(:stops, :sep))
                   AS r(trip_id, stop_id)
            ), t AS (
              SELECT DISTINCT ON (t.trip_id) t.trip_id, t.service_date, t.route_id, t.headsign
              FROM trip t
              WHERE t.trip_id IN (SELECT trip_id FROM req)
              ORDER BY t.trip_id, abs(t.service_date - CAST(:today AS date))
            )
            SELECT req.trip_id, req.stop_id, t.service_date, r.route_id, r.nucleo_id,
                   r.short_name, r.color, r.text_color,
                   coalesce(t.headsign, last_stop.name) AS destination,
                   s.name AS stop_name, st.stop_sequence, st.arrival_at, st.departure_at
            FROM req
            JOIN t USING (trip_id)
            JOIN route r ON r.route_id = t.route_id
            LEFT JOIN LATERAL (
              SELECT ls.stop_id FROM stop_time ls
              WHERE ls.trip_id = t.trip_id AND ls.service_date = t.service_date
              ORDER BY ls.stop_sequence DESC LIMIT 1
            ) ls ON true
            LEFT JOIN stop last_stop ON last_stop.stop_id = ls.stop_id
            LEFT JOIN stop s ON s.stop_id = req.stop_id
            LEFT JOIN LATERAL (
              SELECT st.stop_sequence, st.arrival_at, st.departure_at FROM stop_time st
              WHERE st.trip_id = t.trip_id AND st.service_date = t.service_date
                AND st.stop_id = req.stop_id
              ORDER BY st.stop_sequence LIMIT 1
            ) st ON true
            """)
        .param("trips", trips)
        .param("stops", stops)
        .param("sep", SEPARATOR)
        .param("today", today)
        .query((rs, n) -> {
          var arrival = rs.getObject("arrival_at", OffsetDateTime.class);
          var departure = rs.getObject("departure_at", OffsetDateTime.class);
          contexts.put(
              new TripStop(rs.getString("trip_id"), rs.getString("stop_id")),
              new TripContext(
                  rs.getObject("service_date", LocalDate.class),
                  rs.getString("route_id"),
                  rs.getString("nucleo_id"),
                  rs.getString("short_name"),
                  rs.getString("color"),
                  rs.getString("text_color"),
                  rs.getString("destination"),
                  rs.getString("stop_name"),
                  arrival == null ? null : arrival.toInstant(),
                  departure == null ? null : departure.toInstant(),
                  rs.getObject("stop_sequence", Integer.class)));
          return null;
        })
        .list();
    return contexts;
  }

  /** A stop by id, with the núcleos that serve it; empty if it is not served in the window. */
  public Optional<Stop> stop(String stopId) {
    return stops(null).stream().filter(s -> s.id().equals(stopId)).findFirst();
  }

  /**
   * A trip and all its stops in order. When the id exists on several service dates, the one closest
   * to {@code today} is returned.
   */
  public Optional<TripSchedule> trip(String tripId, LocalDate today) {
    List<TripRow> rows =
        jdbc.sql(
                """
                WITH t AS (
                  SELECT trip_id, service_date, route_id, headsign FROM trip
                  WHERE trip_id = :trip
                  ORDER BY abs(service_date - CAST(:today AS date)) LIMIT 1
                )
                SELECT t.trip_id, t.service_date, r.route_id, r.nucleo_id, r.short_name, r.color,
                       r.text_color, t.headsign, st.stop_sequence, st.stop_id, s.name,
                       st.arrival_at, st.departure_at
                FROM t
                JOIN route r USING (route_id)
                JOIN stop_time st ON st.trip_id = t.trip_id AND st.service_date = t.service_date
                JOIN stop s ON s.stop_id = st.stop_id
                ORDER BY st.stop_sequence
                """)
            .param("trip", tripId)
            .param("today", today)
            .query((rs, n) ->
                new TripRow(
                    new TripSchedule(
                        rs.getString("trip_id"),
                        rs.getObject("service_date", LocalDate.class),
                        rs.getString("route_id"),
                        rs.getString("nucleo_id"),
                        rs.getString("short_name"),
                        rs.getString("color"),
                        rs.getString("text_color"),
                        rs.getString("headsign"),
                        List.of()),
                    new ScheduledStop(
                        rs.getInt("stop_sequence"),
                        rs.getString("stop_id"),
                        rs.getString("name"),
                        instant(rs.getObject("arrival_at", OffsetDateTime.class)),
                        instant(rs.getObject("departure_at", OffsetDateTime.class)))))
            .list();
    if (rows.isEmpty()) {
      return Optional.empty();
    }
    TripSchedule h = rows.getFirst().trip();
    List<ScheduledStop> stops = rows.stream().map(TripRow::stop).toList();
    return Optional.of(
        new TripSchedule(
            h.tripId(),
            h.serviceDate(),
            h.routeId(),
            h.nucleoId(),
            h.line(),
            h.color(),
            h.textColor(),
            h.destination() != null ? h.destination() : stops.getLast().name(),
            stops));
  }

  /** One row of {@link #trip}: the trip columns repeat on every stop. */
  private record TripRow(TripSchedule trip, ScheduledStop stop) {}

  /** Ids of the routes with at least one trip calling at a stop in the current window. */
  public Set<String> routeIdsAt(String stopId) {
    return Set.copyOf(
        jdbc.sql(
                """
                SELECT DISTINCT t.route_id
                FROM stop_time st
                JOIN trip t ON t.trip_id = st.trip_id AND t.service_date = st.service_date
                WHERE st.stop_id = :stop
                """)
            .param("stop", stopId)
            .query(String.class)
            .list());
  }

  /**
   * Scheduled departures from a stop between {@code from} (inclusive) and {@code to} (exclusive),
   * by departure time. A trip's last stop is not a departure and is left out.
   */
  public List<ScheduledDeparture> departures(String stopId, Instant from, Instant to) {
    return jdbc.sql(
            """
            SELECT st.trip_id, st.service_date, st.stop_sequence, st.departure_at,
                   r.route_id, r.nucleo_id, r.short_name, r.color, r.text_color,
                   coalesce(t.headsign, last_stop.name) AS destination
            FROM stop_time st
            JOIN trip t ON t.trip_id = st.trip_id AND t.service_date = st.service_date
            JOIN route r ON r.route_id = t.route_id
            JOIN LATERAL (
              SELECT ls.stop_id, ls.stop_sequence FROM stop_time ls
              WHERE ls.trip_id = st.trip_id AND ls.service_date = st.service_date
              ORDER BY ls.stop_sequence DESC LIMIT 1
            ) ls ON true
            JOIN stop last_stop ON last_stop.stop_id = ls.stop_id
            WHERE st.stop_id = :stop
              AND st.departure_at >= :from AND st.departure_at < :to
              AND st.stop_sequence < ls.stop_sequence
            ORDER BY st.departure_at, st.trip_id
            """)
        .param("stop", stopId)
        .param("from", OffsetDateTime.ofInstant(from, ZoneOffset.UTC))
        .param("to", OffsetDateTime.ofInstant(to, ZoneOffset.UTC))
        .query((rs, n) ->
            new ScheduledDeparture(
                rs.getString("trip_id"),
                rs.getObject("service_date", LocalDate.class),
                rs.getInt("stop_sequence"),
                instant(rs.getObject("departure_at", OffsetDateTime.class)),
                rs.getString("route_id"),
                rs.getString("nucleo_id"),
                rs.getString("short_name"),
                rs.getString("color"),
                rs.getString("text_color"),
                rs.getString("destination")))
        .list();
  }

  private static Instant instant(OffsetDateTime value) {
    return value == null ? null : value.toInstant();
  }

  /**
   * @param destination headsign, or the name of the last stop
   * @param stops in stop sequence order
   */
  public record TripSchedule(
      String tripId,
      LocalDate serviceDate,
      String routeId,
      String nucleoId,
      String line,
      String color,
      String textColor,
      String destination,
      List<ScheduledStop> stops) {

    public TripSchedule {
      stops = List.copyOf(stops);
    }
  }

  public record ScheduledStop(
      int sequence, String stopId, String name, Instant arrivalAt, Instant departureAt) {}

  /**
   * @param sequence stop sequence of the departure stop within the trip
   */
  public record ScheduledDeparture(
      String tripId,
      LocalDate serviceDate,
      int sequence,
      Instant departureAt,
      String routeId,
      String nucleoId,
      String line,
      String color,
      String textColor,
      String destination) {}

  private static final String SEPARATOR = ",";

  /** A trip and the stop it is at or heading to ({@code stopId} may be null). */
  public record TripStop(String tripId, String stopId) {}

  /**
   * @param destination headsign, or the name of the trip's last stop (Renfe leaves headsigns blank)
   * @param stopName name of the requested stop; null if unknown
   * @param arrivalAt scheduled arrival at the requested stop; null if the trip does not call there
   * @param departureAt scheduled departure from the requested stop
   * @param stopSequence of the requested stop within the trip; null if the trip does not call there
   */
  public record TripContext(
      LocalDate serviceDate,
      String routeId,
      String nucleoId,
      String line,
      String color,
      String textColor,
      String destination,
      String stopName,
      Instant arrivalAt,
      Instant departureAt,
      Integer stopSequence) {}

  public record Nucleo(String id, String name, int routes, int stops) {}

  /**
   * @param line short name of the line that runs on it, e.g. "C1"
   * @param points the track, thinned at import time
   */
  public record Shape(
      String id,
      String nucleoId,
      String line,
      String color,
      String textColor,
      List<GeoPoint> points) {

    private Shape immutable() {
      return new Shape(id, nucleoId, line, color, textColor, List.copyOf(points));
    }
  }

  /**
   * @param type GTFS route_type: 2 rail, 3 bus (replacement services)
   */
  public record Route(
      String id,
      String nucleoId,
      String shortName,
      String longName,
      int type,
      String color,
      String textColor) {}

  /**
   * @param wheelchairBoarding GTFS value: 0 or null unknown, 1 accessible, 2 not accessible
   */
  public record Stop(
      String id,
      String name,
      double lat,
      double lon,
      Integer wheelchairBoarding,
      List<String> nucleos) {}
}
