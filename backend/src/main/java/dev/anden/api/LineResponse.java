package dev.anden.api;

import java.util.Locale;

/**
 * A line as the API shows it wherever a train appears.
 *
 * @param name short name, e.g. "C1"
 * @param color CSS hex, e.g. "#73B6E0"
 */
record LineResponse(String id, String name, String color, String textColor) {

  /** Null when the route is unknown (a train missing from the schedule). */
  static LineResponse of(String routeId, String name, String color, String textColor) {
    return routeId == null ? null : new LineResponse(routeId, name, hex(color), hex(textColor));
  }

  private static String hex(String color) {
    return color == null ? null : "#" + color.toUpperCase(Locale.ROOT);
  }
}
