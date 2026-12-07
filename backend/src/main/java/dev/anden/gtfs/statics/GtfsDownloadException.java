package dev.anden.gtfs.statics;

/** The GTFS feed could not be downloaded. */
public class GtfsDownloadException extends RuntimeException {

  public GtfsDownloadException(String message) {
    super(message);
  }

  public GtfsDownloadException(String message, Throwable cause) {
    super(message, cause);
  }
}
