package dev.anden.gtfs.statics;

/** Row counts of one import into the schedule tables. */
public record ImportResult(
    ScheduleWindow window, int routes, int stops, int trips, int stopTimes) {}
