-- Delay of each train at each stop it was seen at (D-027): one row per service date, trip and
-- stop, upserted on every realtime snapshot. Partitioned by service date; the application creates
-- each day's partition before writing to it, and old partitions are dropped after 30 days (D-009).
create table punctuality_observation (
    service_date  date not null,
    trip_id       text not null,
    stop_sequence integer not null,
    stop_id       text not null,
    nucleo_id     text not null,
    route_id      text not null,
    line          text not null,
    -- Scheduled time at the stop: the departure, or the arrival if the train was only seen coming.
    scheduled_at  timestamptz not null,
    delay_secs    integer not null,
    -- What the delay was read from: 0 incoming, 1 stopped at the stop, 2 departed from it.
    evidence      smallint not null,
    -- When the position that gave the delay was measured.
    observed_at   timestamptz not null,
    primary key (service_date, trip_id, stop_sequence)
) partition by range (service_date);
