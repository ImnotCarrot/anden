package dev.anden.gtfs.realtime;

/** A feed could not be read: network error, timeout or unexpected HTTP status. */
class RealtimeFetchException extends RuntimeException {

  RealtimeFetchException(String message) {
    super(message);
  }

  RealtimeFetchException(String message, Throwable cause) {
    super(message, cause);
  }
}
