package dev.anden.gtfs.statics;

/** Renfe-specific conventions of the Cercanías GTFS. */
final class Nucleos {

  private static final int NAME_WIDTH = 40;

  private Nucleos() {}

  /**
   * Renfe writes {@code route_long_name} as two fixed-width fields, origin and destination padded
   * to 40 characters and joined by "-" ({@code "Murcia del Carmen<23 spaces>-Alacant Terminal"}).
   * Either side may be blank. Returns {@code "Origin - Destination"}, the non-blank side alone, or
   * {@code null}; any other format is returned with its whitespace collapsed.
   */
  static String routeLongName(String raw) {
    if (raw == null || raw.isBlank()) {
      return null;
    }
    if (raw.length() > NAME_WIDTH && raw.charAt(NAME_WIDTH) == '-') {
      String origin = raw.substring(0, NAME_WIDTH).strip();
      String destination = raw.substring(NAME_WIDTH + 1).strip();
      if (origin.isEmpty() && destination.isEmpty()) {
        return null;
      }
      if (origin.isEmpty() || destination.isEmpty()) {
        return origin.isEmpty() ? destination : origin;
      }
      return origin + " - " + destination;
    }
    return raw.strip().replaceAll("\\s+", " ");
  }

  /**
   * The núcleo (Cercanías network) is the first two digits of {@code route_id}, for example {@code
   * 41T0001C1} belongs to 41 (Murcia/Alicante). Verified against the feed in docs/DATA_SOURCES.md.
   */
  static String fromRouteId(String routeId) {
    if (routeId == null || routeId.length() < 2) {
      throw new IllegalArgumentException("Cannot derive núcleo from route_id '" + routeId + "'");
    }
    return routeId.substring(0, 2);
  }
}
