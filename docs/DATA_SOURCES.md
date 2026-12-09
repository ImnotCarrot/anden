# Fuentes de datos

Regla: antes de usar o reactivar una fuente, **se hace una petición real**, se comprueba el formato y las condiciones de uso, y se anota aquí con la fecha. Nunca se escriben URLs de memoria.

## Renfe Cercanías (en uso)

| Recurso | URL | Formato | Verificación |
|---|---|---|---|
| Posiciones de los trenes | `https://gtfsrt.renfe.com/vehicle_positions.pb` (también `.json`) | GTFS-RT `VehiclePosition` | 2026-12-07: 200, 407 trenes, datos de hace 6 s, `Cache-Control: max-age=30` |
| Retrasos y cancelaciones | `https://gtfsrt.renfe.com/trip_updates.pb` | GTFS-RT `TripUpdate` | 2026-12-07: 200, 410 viajes (8 `CANCELED`) |
| Incidencias | `https://gtfsrt.renfe.com/alerts.pb` | GTFS-RT `Alert` | 2026-12-07: 200, 67 avisos |
| Horarios | `https://ssl.renfe.com/ftransit/Fichero_CER_FOMENTO/fomento_transit.zip` | GTFS (zip) | 2026-12-07: 200, 16 MB; ficheros fechados a las 04:07 del mismo día |

### Lo que se ha observado en los datos (2026-12-07)
- **Horarios**: `agency`, `calendar`, `routes` (281), `stops` (1 152), `trips` (134 810), `stop_times` (1 838 724 filas, 278 MB), `shapes` y `transfers`.
- **Campos con relleno**: los valores vienen con espacios a la derecha (`10T0001C1  `, `C1  `); hay que recortarlos al leer.
- **Calendario de un solo día**: cada `service_id` vale para una fecha concreta (`1040L` → solo el 2026-12-07). El feed cubre unas semanas, de ahí su tamaño.
- **Identificadores**:
  - `trip_id` = `service_id` + número de tren + línea (`1040L19799C1`);
  - los dos primeros dígitos de `route_id`, `service_id` y `trip_id` indican el núcleo. El mapeo se confirmó con `routes.txt` (ver tabla siguiente).
- **`route_long_name` de ancho fijo**: origen y destino rellenados a 40 caracteres y unidos por «-» (`Murcia del Carmen<23 espacios>-Alacant Terminal`). Las 281 rutas lo cumplen y algunas tienen un lado vacío. El importador lo convierte en «Origen - Destino».
- **Horas de más de 24:00**: hasta `25:09:00` (9 247 filas). Codificación UTF-8 en todos los ficheros, sin BOM.
- **`route_type`**: 228 rutas de tren (2) y 53 de autobús (3, servicios por carretera).
- **Paradas compartidas**: 17 paradas las usan dos núcleos (León y Bilbao comparten la línea de ancho métrico). Por eso la relación parada–núcleo es de muchos a muchos (`stop_nucleo`).
- **ETag variable**: dos descargas del mismo fichero el mismo día devolvieron ETag distinto (`"6b162338-f24c60"` y `"6b16232b-f24c60"`), seguramente por servidores distintos tras el balanceador. Una petición condicional puede bajar el zip aunque no haya cambiado. Reimportar cuesta unos 2 s, así que no se compensa.
- **Tiempo real ↔ horarios**: el 100 % de los `tripId` en vivo existen en `trips.txt`, y 406 de 407 `stopId` en `stops.txt`.
- **Retrasos**: cada `TripUpdate` trae un `delay` global (segundos) y normalmente una sola `stopTimeUpdate` (la próxima parada).
- **Avisos**: texto libre en español, ligado a `stopId` o a rutas.
- El `robots.txt` de `gtfsrt.renfe.com` devuelve una página de rechazo del cortafuegos, no un robots.txt real. Lo que cuenta son las condiciones del portal de datos.

### Tiempo real (comprobado el 2026-12-07 a las 18:03)
- **Peticiones condicionales**: con `If-None-Match` y el ETag recibido, el servidor responde **304** si no hay datos nuevos. `If-Modified-Since` se ignora (devuelve 200). El lector usa solo el ETag.
- **Cabeceras**: `Cache-Control: max-age=30` y `public` llegan como dos cabeceras separadas. `Last-Modified` coincide con el `timestamp` de la cabecera GTFS-RT (±1 s).
- **Codificación**: el `.pb` trae los textos en UTF-8 correcto («Próximo»), pero la variante `.json` los sirve con los acentos rotos. Por eso se lee siempre el `.pb`.
- **Contenido de esa lectura** (grabada como fixture en `backend/src/test/resources/gtfsrt/`): 414 posiciones, 415 `TripUpdate` (4 cancelados, sin `stopTimeUpdate`) y 71 avisos.
  - Estados de los trenes: `STOPPED_AT`, `INCOMING_AT` e `IN_TRANSIT_TO`. Algunas etiquetas llevan la vía (`C5-23731-PLATF.(5)`).
  - Las `stopTimeUpdate` solo traen `arrival` (retraso y hora), sin `stop_sequence` ni `departure`.
  - Los avisos solo rellenan `descriptionText` (en español), con un periodo sin fin. Solo uno indica efecto (`MODIFIED_SERVICE`); ninguno, causa.
- **Avisos** (lectura del 2026-12-09 a las 11:46, 69 avisos; la grabación del día 7 es igual en todo lo siguiente):
  - Cada aviso va ligado **o a rutas o a paradas**, nunca a las dos (37 a rutas, 32 a paradas). Los de rutas nombran cada variante por separado (`10T0017C5`, `10T0018C5`… para la C5) y alguno de Rodalies nombra 100 rutas de 18 líneas.
  - **Ids repetidos**: `AVISO_526429` y `AVISO_525563` llegan dos veces, con el mismo texto y listas de rutas distintas. anden los junta (D-018).
  - Algunos avisos nombran rutas que no estaban en un GTFS de dos días antes (12 rutas de Rodalies, como `51T0191R2`); con el GTFS del mismo día aparecen todas.
  - **Formato de `route_id`**: núcleo + `T` + 4 dígitos + nombre corto (`10T0017C5` → núcleo 10, línea C5). Lo cumplen las 281 rutas del GTFS del 2026-12-07.
  - El texto lleva a veces etiquetas (`#MadC5`), saltos de línea, tabuladores al final y, en Bilbao y San Sebastián, euskera y español separados por `//`, aunque el idioma declarado es `es`. Ningún aviso trae fin ni URL.
- **Retrasos negativos**: el feed también da adelantos (`delay: -120` en un C3 en Madrid-Atocha, 2026-12-07 a las 18:44). Se muestran tal cual, sin redondear a 0.

### Trazados (`shapes.txt`, GTFS del 2026-12-09)
- **Tamaño**: 144 trazados y 123 734 puntos (4,2 MB). Entre 19 y 3 345 puntos por trazado, unos 860 de media; a menudo, un punto cada pocos metros. Columnas: `shape_id`, `shape_pt_lat`, `shape_pt_lon` y `shape_pt_sequence`, sin `shape_dist_traveled`. Los puntos vienen ordenados.
- **Identificadores**: `núcleo_línea` y su inverso `núcleo_línea_INV` (`10_C2`, `10_C2_INV`, `51_R17`). Los 144 lo cumplen.
- **Relación con los viajes**: la cabecera `shape_id` de `trips.txt` viene rellenada con espacios, como los valores. Cada ruta usa **un solo** trazado, cada trazado es de **una sola** línea, y 59 trazados los comparten varias rutas de la misma línea. 894 de 134 777 viajes no tienen trazado (10 rutas, por ejemplo `40T0007C3`).
- **Sentidos**: los 72 pares `X` / `X_INV` son el mismo recorrido en sentido contrario. La distancia máxima de los puntos de uno a la línea del otro es de 0 m.
- **Importación real (ventana del 8 al 10 de diciembre)**: 133 trazados. Simplificados a 10 m quedan 22 393 puntos (2,4 MB con índices). En la ventana hay 68 viajes sin trazado. La importación completa tardó 4,4 s.

### Núcleos (prefijo de `route_id`, confirmado el 2026-12-07)
El GTFS no trae los nombres. Se asignaron por las cabeceras de las rutas de cada prefijo y se cargan en la tabla `nucleo` (migración `V2__nucleos.sql`).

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
Ventana del 6 al 8 de diciembre. El feed empieza el día 7, así que el día 6 no tiene viajes. Resultado: 281 rutas, 1 152 paradas, 8 609 viajes y 108 963 `stop_times`, en 1,8 s. La BD ocupa 27 MB. Los 402 `tripId` del tiempo real de ese momento existen en `trip` (100 %).

### Uso responsable
- Lectura cada **30 s como máximo** (el `max-age` del propio feed), con peticiones condicionales cuando sea posible y un User-Agent identificable con la URL del repo.
- Horarios: una descarga al día, condicional (ETag/Last-Modified).
- Atribución visible en la web (ver «Texto de atribución para la web»).

### Licencia y condiciones de uso (verificado el 2026-12-07)
- **Licencia**: [Creative Commons Attribution 4.0 (CC BY 4.0)](https://creativecommons.org/licenses/by/4.0/). Así figura en cada ficha de dataset, y las condiciones generales están en el [aviso legal del portal](https://data.renfe.com/legal). Se permite la reutilización comercial y no comercial.
- **Fichas de los datasets**:
  - Horarios: [horarios-cercanias](https://data.renfe.com/dataset/horarios-cercanias)
  - Posiciones: [ubicacion-vehiculos](https://data.renfe.com/dataset/ubicacion-vehiculos)
  - Retrasos: [horarios-viaje-cercanias](https://data.renfe.com/dataset/horarios-viaje-cercanias)
  - Incidencias: [incidencias-avisos](https://data.renfe.com/dataset/incidencias-avisos)
  - Las fichas de tiempo real indican que los datos se actualizan cada 20 s. Leer cada 30 s, como manda el `max-age` del feed, es suficiente y más respetuoso.
- **Obligaciones** (citas literales de `/legal`), con cómo las cumple anden:

| Obligación | Cómo se cumple |
|---|---|
| «Debe citarse la fuente […]: “Origen de los datos: Renfe Operadora”.» | Pie de todas las páginas de la web y página «Acerca de» con ese texto exacto y enlace a data.renfe.com. También en el README |
| «Debe mencionarse la fecha de la última actualización de los documentos […]» | La web muestra la fecha del GTFS importado (`Last-Modified` del zip) y la marca de tiempo de la última lectura del tiempo real |
| «Está prohibido desnaturalizar el sentido de la información.» | Los retrasos se muestran tal como los da el feed. Las métricas propias (puntualidad) se presentan como **elaboración propia** y explican cómo se calculan |
| «No se podrá indicar, insinuar o sugerir que [el titular] participa, patrocina o apoya la reutilización […]» | Aviso «anden es un proyecto independiente, sin relación con Renfe». No se usa el logotipo de Renfe ni su identidad visual |
| «Deben conservarse […] los metadatos sobre la fecha de actualización y las condiciones de reutilización […]» | Se guardan la fecha y el ETag de cada importación junto a los datos |

- **Responsabilidad**: los datos se usan «bajo su propia cuenta y riesgo», y Renfe «no garantiza la continuidad en la puesta a disposición de los documentos». Por eso la web avisa de que la información es orientativa, y si un feed deja de responder, el estado de salud (`/actuator/health`) pasa a `DEGRADED` cuando sus datos tienen más de 5 minutos (D-019).
- **Marco legal**: Ley 37/2007 de reutilización de la información del sector público y RD 1495/2011.

### Texto de atribución para la web
> Origen de los datos: Renfe Operadora ([data.renfe.com](https://data.renfe.com/)), licencia CC BY 4.0. Horarios actualizados el {fecha del GTFS}; tiempo real a las {hora de la última lectura}. Puntualidad: elaboración propia de anden a partir de esos datos. anden es un proyecto independiente, sin relación con Renfe.

## Mapa base: OpenFreeMap (en uso)

| Recurso | URL | Formato | Verificación |
|---|---|---|---|
| Estilo | `https://tiles.openfreemap.org/styles/positron` | Estilo MapLibre (JSON) | 2026-12-09: 200, 25 KB, `Cache-Control: max-age=86400`, `Access-Control-Allow-Origin: *`; 55 capas, teselas vectoriales `https://tiles.openfreemap.org/planet` (esquema OpenMapTiles) y fuentes Noto Sans |

- **Condiciones** ([openfreemap.org](https://openfreemap.org/) y sus [términos](https://openfreemap.org/tos/), actualizados el 24 de noviembre de 2026): la instancia pública es gratuita, sin registro, claves ni cookies, y sin límite de visualizaciones ni de peticiones. Se permite el uso comercial. Está prohibido descargar teselas de forma automatizada, salvo descargas *offline* pequeñas. El servicio se da «tal cual», sin SLA, y puede dejar de funcionar sin previo aviso.
- **Atribución**: «OpenFreeMap © OpenMapTiles Data from OpenStreetMap», con enlaces. MapLibre la muestra sola en el mapa a partir del estilo (comprobado en el navegador).
- **Datos**: OpenStreetMap ([copyright](https://www.openstreetmap.org/copyright)).
- **Nombres**: las etiquetas del estilo usan `name_en`. Las teselas también traen `name:es` (comprobado en el mapa: «Cataluña», «Lérida», «Gerona»), y la web usa ese.

## Candidatas para más adelante (verificadas el 2026-12-07, sin implementar)

| Fuente | Endpoint | Resultado |
|---|---|---|
| EMT Málaga (GTFS-RT) | `https://gtfs.emtmalaga.es/GTFSRTapi/api/vehicleposition` y `/tripupdate` | 200, sin token |
| EMT Málaga (GTFS) | `https://gtfs.emtmalaga.es/GTFS/google_transit.zip` | 200, 6,7 MB |
| dBus Donostia (GTFS-RT) | `https://opendata.euskadi.eus/transport/moveuskadi/dbus/gtfsrt_dbus_vehicle_positions.pb` | 200 (redirige a S3) |
| Bilbobus | misma ruta con `bilbobus` | 200 pero vacío |
| Bizkaibus | misma ruta con `bizkaibus` | 403 |
| Bus y tranvía de Murcia | Punto de Acceso Nacional (`nap.transportes.gob.es`) | Solo horarios, con registro; sin tiempo real |
