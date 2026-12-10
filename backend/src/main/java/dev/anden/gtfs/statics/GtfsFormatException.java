package dev.anden.gtfs.statics;

public class GtfsFormatException extends RuntimeException {

  public GtfsFormatException(String message) {
    super(message);
  }

  public GtfsFormatException(String message, Throwable cause) {
    super(message, cause);
  }
}
