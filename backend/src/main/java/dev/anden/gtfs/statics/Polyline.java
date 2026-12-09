package dev.anden.gtfs.statics;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/**
 * Douglas-Peucker simplification of a line given in latitude and longitude.
 *
 * <p>Renfe's shapes carry a point every few metres (123 734 points for 144 shapes). Drawn on a map
 * of a whole núcleo, most of them fall on the same pixel, so they are thinned at import time.
 * Distances use an equirectangular projection around the line's mean latitude, which is accurate to
 * well under a metre at the scale of a Cercanías line.
 */
final class Polyline {

  private static final double METRES_PER_DEGREE_LAT = 110_574;
  private static final double METRES_PER_DEGREE_LON_AT_EQUATOR = 111_320;

  private Polyline() {}

  /** The points that keep the line within {@code toleranceMetres} of the original. */
  static List<GeoPoint> simplify(List<GeoPoint> points, double toleranceMetres) {
    if (points.size() < 3) {
      return List.copyOf(points);
    }
    double meanLat = points.stream().mapToDouble(GeoPoint::lat).average().orElseThrow();
    double lonScale = METRES_PER_DEGREE_LON_AT_EQUATOR * Math.cos(Math.toRadians(meanLat));
    int n = points.size();
    double[] x = new double[n];
    double[] y = new double[n];
    for (int i = 0; i < n; i++) {
      x[i] = points.get(i).lon() * lonScale;
      y[i] = points.get(i).lat() * METRES_PER_DEGREE_LAT;
    }

    boolean[] keep = new boolean[n];
    keep[0] = true;
    keep[n - 1] = true;
    // Iterative, so a shape of thousands of points cannot overflow the stack.
    Deque<int[]> pending = new ArrayDeque<>();
    pending.push(new int[] {0, n - 1});
    while (!pending.isEmpty()) {
      int[] span = pending.pop();
      int first = span[0];
      int last = span[1];
      int farthest = -1;
      double max = toleranceMetres;
      for (int i = first + 1; i < last; i++) {
        double d = distanceToSegment(x, y, i, first, last);
        if (d > max) {
          max = d;
          farthest = i;
        }
      }
      if (farthest >= 0) {
        keep[farthest] = true;
        pending.push(new int[] {first, farthest});
        pending.push(new int[] {farthest, last});
      }
    }

    List<GeoPoint> kept = new ArrayList<>();
    for (int i = 0; i < n; i++) {
      if (keep[i]) {
        kept.add(points.get(i));
      }
    }
    return List.copyOf(kept);
  }

  private static double distanceToSegment(double[] x, double[] y, int p, int a, int b) {
    double dx = x[b] - x[a];
    double dy = y[b] - y[a];
    double lengthSquared = dx * dx + dy * dy;
    double t =
        lengthSquared == 0
            ? 0
            : Math.clamp(((x[p] - x[a]) * dx + (y[p] - y[a]) * dy) / lengthSquared, 0, 1);
    return Math.hypot(x[p] - (x[a] + t * dx), y[p] - (y[a] + t * dy));
  }
}
