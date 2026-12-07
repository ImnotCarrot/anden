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
  - los dos primeros dígitos indican el núcleo (10 Madrid, 30 Sevilla, 40 Valencia, 51 Rodalies…). **El mapeo completo está pendiente de confirmar con `routes.txt`.**
- **Tiempo real ↔ horarios**: el 100 % de los `tripId` en vivo existen en `trips.txt`, y 406 de 407 `stopId` en `stops.txt`.
- **Retrasos**: cada `TripUpdate` trae un `delay` global (segundos) y normalmente una sola `stopTimeUpdate` (la próxima parada).
- **Avisos**: texto libre en español, ligado a `stopId` o a rutas.
- El `robots.txt` de `gtfsrt.renfe.com` devuelve una página de rechazo del cortafuegos, no un robots.txt real. Lo que cuenta son las condiciones del portal de datos.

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

- **Responsabilidad**: los datos se usan «bajo su propia cuenta y riesgo», y Renfe «no garantiza la continuidad en la puesta a disposición de los documentos». Por eso la web avisa de que la información es orientativa, y si un feed deja de responder, el estado de salud pasa a «degradado» (fase 2).
- **Marco legal**: Ley 37/2007 de reutilización de la información del sector público y RD 1495/2011.

### Texto de atribución para la web
> Origen de los datos: Renfe Operadora ([data.renfe.com](https://data.renfe.com/)), licencia CC BY 4.0. Horarios actualizados el {fecha del GTFS}; tiempo real a las {hora de la última lectura}. Puntualidad: elaboración propia de anden a partir de esos datos. anden es un proyecto independiente, sin relación con Renfe.

## Candidatas para más adelante (verificadas el 2026-12-07, sin implementar)

| Fuente | Endpoint | Resultado |
|---|---|---|
| EMT Málaga (GTFS-RT) | `https://gtfs.emtmalaga.es/GTFSRTapi/api/vehicleposition` y `/tripupdate` | 200, sin token |
| EMT Málaga (GTFS) | `https://gtfs.emtmalaga.es/GTFS/google_transit.zip` | 200, 6,7 MB |
| dBus Donostia (GTFS-RT) | `https://opendata.euskadi.eus/transport/moveuskadi/dbus/gtfsrt_dbus_vehicle_positions.pb` | 200 (redirige a S3) |
| Bilbobus | misma ruta con `bilbobus` | 200 pero vacío |
| Bizkaibus | misma ruta con `bizkaibus` | 403 |
| Bus y tranvía de Murcia | Punto de Acceso Nacional (`nap.transportes.gob.es`) | Solo horarios, con registro; sin tiempo real |
