/**
 * Realtime module: reads Renfe's GTFS-Realtime feeds (vehicle positions, trip updates and alerts)
 * every 30 s and keeps the latest {@link dev.anden.gtfs.realtime.RealtimeSnapshot} in memory.
 *
 * <p>The protobuf types stay inside this package: the rest of the application only sees immutable
 * records.
 */
package dev.anden.gtfs.realtime;
