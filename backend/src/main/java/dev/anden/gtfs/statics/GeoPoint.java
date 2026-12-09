package dev.anden.gtfs.statics;

/** A WGS 84 position, as GTFS gives it. */
public record GeoPoint(double lat, double lon) {}
