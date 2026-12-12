-- Columns the import filled but nothing reads: the absolute instants (arrival_at, departure_at)
-- already cover the GTFS seconds, and the API does not expose trip accessibility or blocks.
-- The staging copies lose them too, so the swap's SELECT * keeps matching.
alter table trip drop column wheelchair_accessible, drop column block_id;
alter table trip_staging drop column wheelchair_accessible, drop column block_id;
alter table stop_time drop column arrival_secs, drop column departure_secs;
alter table stop_time_staging drop column arrival_secs, drop column departure_secs;
