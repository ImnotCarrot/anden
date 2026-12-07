-- Static schedule (GTFS) for the current window: yesterday, today and tomorrow (D-009).
-- Rebuilt by the daily import; staging tables are loaded with COPY and swapped in one transaction.

create table route (
    route_id    text primary key,
    nucleo_id   text not null,
    short_name  text not null,
    long_name   text,
    route_type  smallint not null,
    color       text,
    text_color  text
);

create table stop (
    stop_id             text primary key,
    name                text not null,
    lat                 double precision not null,
    lon                 double precision not null,
    wheelchair_boarding smallint
);

-- One row per trip and service date: GTFS trips can run on several dates.
create table trip (
    trip_id               text not null,
    service_date          date not null,
    route_id              text not null,
    headsign              text,
    wheelchair_accessible smallint,
    block_id              text,
    shape_id              text,
    primary key (trip_id, service_date)
);

-- GTFS times (seconds since "noon minus 12h", may exceed 24:00) are kept as-is and also
-- resolved to absolute instants, so queries never have to deal with DST or overflow.
create table stop_time (
    trip_id        text not null,
    service_date   date not null,
    stop_sequence  integer not null,
    stop_id        text not null,
    arrival_secs   integer,
    departure_secs integer,
    arrival_at     timestamptz,
    departure_at   timestamptz,
    primary key (trip_id, service_date, stop_sequence)
);

create index stop_time_stop_departure_idx on stop_time (stop_id, departure_at);

-- Derived at import time: which núcleos serve each stop (a few stops are shared).
create table stop_nucleo (
    stop_id   text not null,
    nucleo_id text not null,
    primary key (stop_id, nucleo_id)
);

create unlogged table route_staging     (like route);
create unlogged table stop_staging      (like stop);
create unlogged table trip_staging      (like trip);
create unlogged table stop_time_staging (like stop_time);

-- Provenance of every import (Renfe Data requires keeping the update date of the data).
create table feed_import (
    import_id     bigint generated always as identity primary key,
    source_url    text not null,
    etag          text,
    last_modified timestamptz,
    window_start  date not null,
    window_end    date not null,
    routes        integer not null,
    stops         integer not null,
    trips         integer not null,
    stop_times    integer not null,
    started_at    timestamptz not null,
    finished_at   timestamptz not null
);
