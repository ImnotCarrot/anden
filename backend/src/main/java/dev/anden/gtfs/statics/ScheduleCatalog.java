package dev.anden.gtfs.statics;

import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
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
                   s.name AS stop_name, st.arrival_at, st.departure_at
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
              SELECT st.arrival_at, st.departure_at FROM stop_time st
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
                  departure == null ? null : departure.toInstant()));
          return null;
        })
        .list();
    return contexts;
  }

  private static final String SEPARATOR = ",";

  /** A trip and the stop it is at or heading to ({@code stopId} may be null). */
  public record TripStop(String tripId, String stopId) {}

  /**
   * @param destination headsign, or the name of the trip's last stop (Renfe leaves headsigns blank)
   * @param stopName name of the requested stop; null if unknown
   * @param arrivalAt scheduled arrival at the requested stop; null if the trip does not call there
   * @param departureAt scheduled departure from the requested stop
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
      Instant departureAt) {}

  public record Nucleo(String id, String name, int routes, int stops) {}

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
