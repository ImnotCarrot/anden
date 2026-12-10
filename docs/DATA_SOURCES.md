# Fuentes de datos

Mi regla: antes de usar o volver a usar una fuente, le hago una petición real, compruebo el formato y las condiciones de uso, y lo apunto aquí con la fecha. Nunca escribo URLs de memoria.

## Renfe Cercanías (en uso)

| Recurso | URL | Formato | Lo que comprobé |
|---|---|---|---|
| Posiciones de los trenes | `https://gtfsrt.renfe.com/vehicle_positions.pb` (también `.json`) | GTFS-RT `VehiclePosition` | 2026-12-07: 200, 407 trenes, datos de hace 6 s, `Cache-Control: max-age=30` |
| Retrasos y cancelaciones | `https://gtfsrt.renfe.com/trip_updates.pb` | GTFS-RT `TripUpdate` | 2026-12-07: 200, 410 viajes (8 `CANCELED`) |
| Incidencias | `https://gtfsrt.renfe.com/alerts.pb` | GTFS-RT `Alert` | 2026-12-07: 200, 67 avisos |
| Horarios | `https://ssl.renfe.com/ftransit/Fichero_CER_FOMENTO/fomento_transit.zip` | GTFS (zip) | 2026-12-07: 200, 16 MB; ficheros fechados a las 04:07 de ese mismo día |

### Lo que vi en los datos (2026-12-07)
- **Horarios**: `agency`, `calendar`, `routes` (281), `stops` (1 152), `trips` (134 810), `stop_times` (1 838 724 filas, 278 MB), `shapes` y `transfers`.
- **Campos con relleno**: los valores vienen con espacios a la derecha (`10T0001C1  `, `C1  `), así que hay que recortarlos al leer.
- **Calendarios de un solo día**: cada `service_id` vale para una fecha concreta (`1040L` → solo el 2026-12-07). El feed cubre unas semanas, y de ahí que pese tanto.
- **Identificadores**:
  - `trip_id` = `service_id` + número de tren + línea (`1040L19799C1`);
  - los dos primeros dígitos de `route_id`, `service_id` y `trip_id` indican el núcleo. Lo confirmé con `routes.txt` (ver la tabla de núcleos).
- **`route_long_name` de ancho fijo**: origen y destino rellenados a 40 caracteres y unidos por «-» (`Murcia del Carmen<23 espacios>-Alacant Terminal`). Las 281 rutas lo cumplen, y algunas tienen un lado vacío. El importador lo convierte en «Origen - Destino».
- **Horas de más de 24:00**: llegan hasta `25:09:00` (9 247 filas). Todos los ficheros están en UTF-8, sin BOM.
- **`route_type`**: 228 rutas de tren (2) y 53 de autobús (3, servicios por carretera).
- **Paradas compartidas**: 17 paradas las usan dos núcleos (León y Bilbao comparten la línea de ancho métrico). Por eso la relación entre parada y núcleo es de muchos a muchos (`stop_nucleo`).
- **ETag variable**: dos descargas del mismo fichero el mismo día me dieron ETag distintos (`"6b162338-f24c60"` y `"6b16232b-f24c60"`), seguramente porque detrás del balanceador hay varios servidores. Una petición condicional puede bajarse el zip aunque no haya cambiado. Reimportar cuesta unos 2 s, así que no merece la pena complicarlo.
- **Tiempo real ↔ horarios**: el 100 % de los `tripId` en vivo están en `trips.txt`, y 406 de 407 `stopId` en `stops.txt`.
- **Retrasos**: cada `TripUpdate` trae un `delay` global (en segundos) y normalmente una sola `stopTimeUpdate`, la de la próxima parada.
- **Avisos**: texto libre en castellano, ligado a un `stopId` o a rutas.
- El `robots.txt` de `gtfsrt.renfe.com` devuelve una página de rechazo del cortafuegos y no un robots.txt de verdad. Lo que vale son las condiciones del portal de datos.

### Tiempo real (lo comprobé el 2026-12-07 a las 18:03)
- **Peticiones condicionales**: si mando `If-None-Match` con el ETag que recibí, el servidor responde 304 cuando no hay datos nuevos. `If-Modified-Since` lo ignora (devuelve 200), así que el lector usa solo el ETag.
- **Cabeceras**: `Cache-Control: max-age=30` y `public` llegan en dos cabeceras separadas. `Last-Modified` coincide con el `timestamp` de la cabecera GTFS-RT (±1 s).
- **Codificación**: el `.pb` trae los textos en UTF-8 correcto («Próximo»), pero el `.json` los sirve con los acentos rotos. Por eso siempre leo el `.pb`.
- **Contenido de esa lectura** (la grabé como fixture en `backend/src/test/resources/gtfsrt/`): 414 posiciones, 415 `TripUpdate` (4 cancelados, sin `stopTimeUpdate`) y 71 avisos.
  - Estados de los trenes: `STOPPED_AT`, `INCOMING_AT` e `IN_TRANSIT_TO`. Algunas etiquetas llevan la vía (`C5-23731-PLATF.(5)`).
  - Las `stopTimeUpdate` solo traen `arrival` (retraso y hora), sin `stop_sequence` ni `departure`.
  - Los avisos solo rellenan `descriptionText` (en castellano), con un periodo sin fin. Solo uno indica el efecto (`MODIFIED_SERVICE`) y ninguno la causa.
- **Avisos** (lectura del 2026-12-09 a las 11:46, con 69 avisos; la grabación del día 7 coincide en todo lo que sigue):
  - Cada aviso va ligado a rutas o a paradas, nunca a las dos (37 a rutas y 32 a paradas). Los de rutas nombran cada variante por separado (`10T0017C5`, `10T0018C5`… para la C5), y alguno de Rodalies nombra 100 rutas de 18 líneas.
  - Hay ids repetidos: `AVISO_526429` y `AVISO_525563` llegan dos veces, con el mismo texto y listas de rutas distintas. anden los junta (D-018).
  - Algunos avisos nombran rutas que no estaban en un GTFS de dos días antes (12 rutas de Rodalies, como `51T0191R2`). Con el GTFS del mismo día aparecen todas.
  - El `route_id` sigue el formato núcleo + `T` + 4 dígitos + nombre corto (`10T0017C5` → núcleo 10, línea C5). Lo cumplen las 281 rutas del GTFS del 2026-12-07.
  - A veces el texto lleva etiquetas (`#MadC5`), saltos de línea o tabuladores al final, y en Bilbao y San Sebastián viene en euskera y castellano separados por `//`, aunque el idioma declarado es `es`. Ningún aviso trae fecha de fin ni URL.
- **Grabación para los E2E** (2026-12-10 a las 10:27, hora de Madrid): 384 posiciones, 388 `TripUpdate` y 73 avisos, en `e2e/wiremock/__files/`. Los 388 viajes están en el GTFS publicado el día 9, que ya cubre el 10. Desde esta lectura el ETag trae un sufijo (`"6b1a707c-7f37:dtagent…"`), que el lector reenvía tal cual. Para los tests recorté ese GTFS a los viajes del día 10 (15 calendarios, 4 978 viajes y 67 172 `stop_times`) con `e2e/scripts/build-gtfs-fixture.mjs` (D-025).
- **Serie de 10 minutos** (2026-12-10, de 11:33 a 11:42 en hora de Madrid, una lectura de cada feed cada 30 s; 418 trenes y 7 562 posiciones):
  - **`IN_TRANSIT_TO` quiere decir «ha salido de»**, no «de camino a», como dice la especificación. En cada parada el ciclo es `INCOMING_AT X → STOPPED_AT X → IN_TRANSIT_TO X`, y después llega `INCOMING_AT` o `STOPPED_AT` de la siguiente. Conté 275 cambios de `STOPPED_AT X` a `IN_TRANSIT_TO X` y solo 1 al revés, y 254 de `IN_TRANSIT_TO X` a la parada siguiente. anden lo lee como `departed` (D-026).
  - La posición se renueva en cada lectura: ninguna se repite entre dos lecturas seguidas. Entre una lectura y la siguiente el tren se queda en la misma parada (6 754 veces) o avanza una (364). Saltarse dos paradas o más pasa muy poco (10 veces), y hay retrocesos de una parada (8), que parecen ruido del GPS.
  - De las 190 paradas intermedias por las que vi pasar un tren, en 169 (89 %) lo vi al menos una vez como `STOPPED_AT`.
  - La `stopTimeUpdate` del `TripUpdate` no es la de la parada de la posición, sino la siguiente (solo coinciden 131 de 7 562). Su retraso es siempre igual al `delay` del viaje y va en minutos enteros.
  - Mientras un tren está parado, su retraso crece un minuto por minuto. Un C5 que no se movió de `INCOMING_AT Humanes` pasó de 86 a 95 minutos en esos 10 minutos.
- **Retrasos negativos**: el feed también da adelantos (`delay: -120` en un C3 en Madrid-Atocha, el 2026-12-07 a las 18:44). Los muestro tal cual, sin redondearlos a 0.

### Trazados (`shapes.txt`, GTFS del 2026-12-09)
- **Tamaño**: 144 trazados y 123 734 puntos (4,2 MB). Cada trazado tiene entre 19 y 3 345 puntos, unos 860 de media, y muchas veces hay un punto cada pocos metros. Las columnas son `shape_id`, `shape_pt_lat`, `shape_pt_lon` y `shape_pt_sequence`, sin `shape_dist_traveled`. Los puntos vienen ordenados.
- **Identificadores**: `núcleo_línea` y su inverso, `núcleo_línea_INV` (`10_C2`, `10_C2_INV`, `51_R17`). Lo cumplen los 144.
- **Relación con los viajes**: la cabecera `shape_id` de `trips.txt` viene rellenada con espacios, igual que los valores. Cada ruta usa un solo trazado y cada trazado es de una sola línea; 59 trazados los comparten varias rutas de la misma línea. 894 de los 134 777 viajes no tienen trazado (son de 10 rutas, por ejemplo `40T0007C3`).
- **Sentidos**: los 72 pares `X` / `X_INV` son el mismo recorrido en sentido contrario. Medí la distancia máxima de los puntos de uno a la línea del otro y es de 0 m.
- **Importación real (ventana del 8 al 10 de diciembre)**: 133 trazados. Simplificados a 10 m se quedan en 22 393 puntos (2,4 MB con índices). En esa ventana hay 68 viajes sin trazado. La importación completa tardó 4,4 s.

### Núcleos (prefijo de `route_id`, lo confirmé el 2026-12-07)
El GTFS no trae los nombres de los núcleos. Los saqué de las cabeceras de las rutas de cada prefijo y los cargo en la tabla `nucleo` (migración `V2__nucleos.sql`).

| Prefijo | Núcleo | Ejemplo de ruta (nombre normalizado) |
|---|---|---|
| 10 | Madrid | Príncipe Pío - Aeropuerto T4 |
| 20 | Asturias | Gijón - Puente de los Fierros |
| 30 | Sevilla | Lora del Río - Lebrija |
| 31 | Cádiz | Cádiz - Aeropuerto de Jerez |
| 32 | Málaga | Málaga Centro Alameda - Fuengirola |
| 40 | Valencia | València Nord - Platja i Grau de Gandia |
| 41 | Murcia/Alicante | Murcia del Carmen - Alacant Terminal |
| 45 | Cartagena | Cartagena - Los Nietos |
| 46 | Ferrol | Ferrol - Ortigueira |
| 47 | León | Asunción-Universidad - Cistierna |
| 51 | Rodalies de Catalunya | Molins de Rei - Maçanet-Massanes |
| 60 | Bilbao | Abando - Santurtzi |
| 61 | San Sebastián | Irun - Brincola |
| 62 | Santander | Santander - Reinosa |
| 70 | Zaragoza | Casetas - Miraflores |

### Importación real (2026-12-07)
Ventana del 6 al 8 de diciembre. El feed empieza el día 7, así que el día 6 no tiene viajes. Resultado: 281 rutas, 1 152 paradas, 8 609 viajes y 108 963 `stop_times`, en 1,8 s. La BD ocupa 27 MB. Los 402 `tripId` que había en tiempo real en ese momento están todos en `trip` (100 %).

### Cómo uso los datos sin abusar
- Leo el tiempo real cada 30 s como mucho (el `max-age` del propio feed), con peticiones condicionales cuando se puede y un User-Agent identificable con la URL del repo.
- Los horarios los descargo una vez al día, con petición condicional (ETag/Last-Modified).
- La atribución se ve en la web (ver «Texto de atribución para la web»).

### Licencia y condiciones de uso (lo comprobé el 2026-12-07)
- **Licencia**: [Creative Commons Attribution 4.0 (CC BY 4.0)](https://creativecommons.org/licenses/by/4.0/). Así aparece en cada ficha de dataset, y las condiciones generales están en el [aviso legal del portal](https://data.renfe.com/legal). Se permite reutilizar los datos con fines comerciales y no comerciales.
- **Fichas de los datasets**:
  - Horarios: [horarios-cercanias](https://data.renfe.com/dataset/horarios-cercanias)
  - Posiciones: [ubicacion-vehiculos](https://data.renfe.com/dataset/ubicacion-vehiculos)
  - Retrasos: [horarios-viaje-cercanias](https://data.renfe.com/dataset/horarios-viaje-cercanias)
  - Incidencias: [incidencias-avisos](https://data.renfe.com/dataset/incidencias-avisos)
  - Las fichas de tiempo real dicen que los datos se actualizan cada 20 s. Leer cada 30 s, como indica el `max-age` del feed, me basta y es más respetuoso.
- **Obligaciones** (citas literales de `/legal`) y cómo las cumplo:

| Obligación | Cómo la cumplo |
|---|---|
| «Debe citarse la fuente […]: “Origen de los datos: Renfe Operadora”.» | En el pie de todas las páginas de la web y en la página «Acerca de», con ese texto exacto y un enlace a data.renfe.com. También en el README |
| «Debe mencionarse la fecha de la última actualización de los documentos […]» | La web enseña la fecha del GTFS importado (`Last-Modified` del zip) y la hora de la última lectura del tiempo real |
| «Está prohibido desnaturalizar el sentido de la información.» | Muestro los retrasos tal como los da el feed. Lo que calculo yo (la puntualidad) lo presento como elaboración propia y explico cómo lo calculo |
| «No se podrá indicar, insinuar o sugerir que [el titular] participa, patrocina o apoya la reutilización […]» | Aviso de que «anden es un proyecto independiente, sin relación con Renfe». No uso el logotipo de Renfe ni su identidad visual |
| «Deben conservarse […] los metadatos sobre la fecha de actualización y las condiciones de reutilización […]» | Guardo la fecha y el ETag de cada importación junto a los datos |

- **Responsabilidad**: los datos se usan «bajo su propia cuenta y riesgo», y Renfe «no garantiza la continuidad en la puesta a disposición de los documentos». Por eso la web avisa de que la información es orientativa, y si un feed deja de responder, el estado de salud (`/actuator/health`) pasa a `DEGRADED` cuando sus datos tienen más de 5 minutos (D-019).
- **Marco legal**: Ley 37/2007 de reutilización de la información del sector público y RD 1495/2011.

### Texto de atribución para la web
> Origen de los datos: Renfe Operadora ([data.renfe.com](https://data.renfe.com/)), licencia CC BY 4.0. Horarios actualizados el {fecha del GTFS}; tiempo real a las {hora de la última lectura}. Puntualidad: elaboración propia de anden a partir de esos datos. anden es un proyecto independiente, sin relación con Renfe.

## Mapa de fondo: OpenFreeMap (en uso)

| Recurso | URL | Formato | Lo que comprobé |
|---|---|---|---|
| Estilo | `https://tiles.openfreemap.org/styles/positron` | Estilo MapLibre (JSON) | 2026-12-09: 200, 25 KB, `Cache-Control: max-age=86400`, `Access-Control-Allow-Origin: *`; 55 capas, teselas vectoriales `https://tiles.openfreemap.org/planet` (esquema OpenMapTiles) y fuentes Noto Sans |

- **Condiciones** (las leí en [openfreemap.org](https://openfreemap.org/) y en sus [términos](https://openfreemap.org/tos/), actualizados el 24 de noviembre de 2026): la instancia pública es gratis, sin registro, claves ni cookies, y no tiene límite de visualizaciones ni de peticiones. Permite el uso comercial. Prohíbe descargar teselas de forma automatizada, salvo descargas *offline* pequeñas. El servicio se ofrece «tal cual», sin SLA, y puede dejar de funcionar sin avisar.
- **Atribución**: «OpenFreeMap © OpenMapTiles Data from OpenStreetMap», con enlaces. MapLibre la pone sola en el mapa a partir del estilo (lo comprobé en el navegador).
- **Datos**: OpenStreetMap ([copyright](https://www.openstreetmap.org/copyright)).
- **Nombres**: las etiquetas del estilo usan `name_en`. Las teselas también traen `name:es` (en el mapa sale «Cataluña», «Lérida», «Gerona»), así que la web usa ese.

## Candidatas para más adelante (comprobadas el 2026-12-07, sin implementar)

| Fuente | Endpoint | Resultado |
|---|---|---|
| EMT Málaga (GTFS-RT) | `https://gtfs.emtmalaga.es/GTFSRTapi/api/vehicleposition` y `/tripupdate` | 200, sin token |
| EMT Málaga (GTFS) | `https://gtfs.emtmalaga.es/GTFS/google_transit.zip` | 200, 6,7 MB |
| dBus Donostia (GTFS-RT) | `https://opendata.euskadi.eus/transport/moveuskadi/dbus/gtfsrt_dbus_vehicle_positions.pb` | 200 (redirige a S3) |
| Bilbobus | misma ruta con `bilbobus` | 200 pero vacío |
| Bizkaibus | misma ruta con `bizkaibus` | 403 |
| Málaga, posiciones (CSV municipal) | `datosabiertos.malaga.eu/…/lineasyubicaciones.csv` | 200, se actualiza cada minuto, CC BY 4.0 |
| Bus y tranvía de Murcia | Punto de Acceso Nacional (`nap.transportes.gob.es`) | Solo horarios, con registro; sin tiempo real |
