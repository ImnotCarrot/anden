package dev.anden.gtfs.realtime;

/** Published after a poll that brought new data from at least one feed. */
public record RealtimeSnapshotUpdated(RealtimeSnapshot snapshot) {}
