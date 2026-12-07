package dev.anden.gtfs.statics;

import java.util.List;
import java.util.Optional;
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
