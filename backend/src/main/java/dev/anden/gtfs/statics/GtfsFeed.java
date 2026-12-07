package dev.anden.gtfs.statics;

import java.nio.file.Path;
import java.time.Instant;

/**
 * A GTFS zip on disk and where it came from.
 *
 * @param downloaded false when the server answered 304 and the cached copy is reused
 */
record GtfsFeed(
    Path zip, String sourceUrl, String etag, Instant lastModified, boolean downloaded) {}
