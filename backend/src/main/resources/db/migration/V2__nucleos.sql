-- Renfe identifies each Cercanías network (núcleo) by the first two digits of route_id,
-- trip_id and service_id. The GTFS has no names for them: these were assigned from the
-- terminus of each prefix's routes in the feed of 2026-12-07 (see docs/DATA_SOURCES.md).
create table nucleo (
    nucleo_id text primary key,
    name      text not null
);

insert into nucleo (nucleo_id, name) values
    ('10', 'Madrid'),
    ('20', 'Asturias'),
    ('30', 'Sevilla'),
    ('31', 'Cádiz'),
    ('32', 'Málaga'),
    ('40', 'Valencia'),
    ('41', 'Murcia/Alicante'),
    ('45', 'Cartagena'),
    ('46', 'Ferrol'),
    ('47', 'León'),
    ('51', 'Rodalies de Catalunya'),
    ('60', 'Bilbao'),
    ('61', 'San Sebastián'),
    ('62', 'Santander'),
    ('70', 'Zaragoza');
