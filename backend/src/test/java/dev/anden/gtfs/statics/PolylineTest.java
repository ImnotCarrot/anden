package dev.anden.gtfs.statics;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class PolylineTest {

  // About 1 m of latitude.
  private static final double METRE = 1 / 110_574.0;

  @Test
  void dropsPointsOnAStraightLine() {
    List<GeoPoint> line = new ArrayList<>();
    for (int i = 0; i <= 100; i++) {
      line.add(new GeoPoint(38.0 + i * 0.001, -1.1));
    }

    assertThat(Polyline.simplify(line, 10)).containsExactly(line.getFirst(), line.getLast());
  }

  @Test
  void keepsADetourLargerThanTheTolerance() {
    GeoPoint start = new GeoPoint(38.0, -1.1);
    GeoPoint bump = new GeoPoint(38.0 + 30 * METRE, -1.09);
    GeoPoint end = new GeoPoint(38.0, -1.08);

    assertThat(Polyline.simplify(List.of(start, bump, end), 10)).containsExactly(start, bump, end);
    assertThat(Polyline.simplify(List.of(start, bump, end), 50)).containsExactly(start, end);
  }

  @Test
  void keepsTheEndsOfALoop() {
    GeoPoint a = new GeoPoint(38.0, -1.1);
    GeoPoint b = new GeoPoint(38.01, -1.1);

    assertThat(Polyline.simplify(List.of(a, b, a), 10)).containsExactly(a, b, a);
  }

  @Test
  void leavesShortLinesAlone() {
    List<GeoPoint> two = List.of(new GeoPoint(38, -1), new GeoPoint(38.1, -1));

    assertThat(Polyline.simplify(two, 10)).isEqualTo(two);
    assertThat(Polyline.simplify(List.of(), 10)).isEmpty();
  }

  @Test
  void thinsARealShapeWithoutStrayingFromIt() throws IOException {
    List<GeoPoint> c1 =
        Files.readAllLines(Path.of("src/test/resources/gtfs/murcia-mini/shapes.txt")).stream()
            .filter(line -> line.startsWith("41_C1,"))
            .map(line -> line.split(","))
            .map(f -> new GeoPoint(Double.parseDouble(f[1]), Double.parseDouble(f[2])))
            .toList();

    List<GeoPoint> thin = Polyline.simplify(c1, 10);

    assertThat(c1).hasSize(2147);
    assertThat(thin.size()).isLessThan(c1.size() / 5);
    assertThat(thin.getFirst()).isEqualTo(c1.getFirst());
    assertThat(thin.getLast()).isEqualTo(c1.getLast());
    // Every original point stays within the tolerance of the thinned line.
    for (GeoPoint point : c1) {
      assertThat(distanceToLine(point, thin)).isLessThanOrEqualTo(10.01);
    }
  }

  /** Metres from a point to the nearest segment, measured like Polyline does. */
  private static double distanceToLine(GeoPoint p, List<GeoPoint> line) {
    double lonScale = 111_320 * Math.cos(Math.toRadians(p.lat()));
    double best = Double.MAX_VALUE;
    for (int i = 1; i < line.size(); i++) {
      double ax = line.get(i - 1).lon() * lonScale;
      double ay = line.get(i - 1).lat() * 110_574;
      double bx = line.get(i).lon() * lonScale;
      double by = line.get(i).lat() * 110_574;
      double px = p.lon() * lonScale;
      double py = p.lat() * 110_574;
      double dx = bx - ax;
      double dy = by - ay;
      double len = dx * dx + dy * dy;
      double t = len == 0 ? 0 : Math.clamp(((px - ax) * dx + (py - ay) * dy) / len, 0, 1);
      best = Math.min(best, Math.hypot(px - (ax + t * dx), py - (ay + t * dy)));
    }
    return best;
  }
}
