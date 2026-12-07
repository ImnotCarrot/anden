package dev.anden.gtfs.statics;

/** The GTFS feed does not have the shape the importer expects. */
public class GtfsFormatException extends RuntimeException {

  public GtfsFormatException(String message) {
    super(message);
  }

  public GtfsFormatException(String message, Throwable cause) {
    super(message, cause);
  }
}
