-- Shapes of the trips in the window, thinned at import time (D-023). Rebuilt with the schedule.
create table shape_point (
    shape_id text not null,
    seq      integer not null,
    lat      double precision not null,
    lon      double precision not null,
    primary key (shape_id, seq)
);

create unlogged table shape_point_staging (like shape_point);
