package dev.anden.gtfs.realtime;

/** A feed answered but its body is not a valid GTFS-Realtime message. */
class RealtimeFormatException extends RuntimeException {

  RealtimeFormatException(String message, Throwable cause) {
    super(message, cause);
  }
}
