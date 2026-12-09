package dev.anden.gtfs.statics;

/**
 * Row counts of one import into the schedule tables.
 *
 * @param shapes shapes drawn by the trips of the window (each one a line of points)
 */
public record ImportResult(
    ScheduleWindow window, int routes, int stops, int trips, int stopTimes, int shapes) {}
