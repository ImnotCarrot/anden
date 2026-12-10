-- Punctuality aggregated by service date, line, station and hour (D-028), kept for good.
-- Only departures count: the delay seen when the train leaves the station (D-027).
create table punctuality_daily (
    service_date date not null,
    nucleo_id    text not null,
    line         text not null,
    stop_id      text not null,
    -- Hour of the scheduled departure, in Madrid time (0-23).
    hour         smallint not null,
    -- Departures in the schedule; null when the schedule of that day was no longer loaded.
    scheduled    integer,
    -- Departures seen in realtime, and how late: under 1 min (early included), 1 to 5, over 5.
    observed     integer not null,
    on_time      integer not null,
    late         integer not null,
    very_late    integer not null,
    delay_sum    bigint not null,
    delay_max    integer,
    primary key (service_date, nucleo_id, line, stop_id, hour)
);

-- Days already aggregated, with their totals; a day is aggregated once its trains have finished.
create table punctuality_day (
    service_date  date primary key,
    aggregated_at timestamptz not null,
    observations  integer not null,
    observed      integer not null,
    scheduled     integer
);
