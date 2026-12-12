# Arquitectura

Es un monolito modular: un único servicio Spring Boot dividido en módulos con límites claros (los compruebo con ArchUnit en `ArchitectureTest`, D-033), una base de datos PostgreSQL y una SPA en React. Para la carga real, unos 400 trenes y una lectura cada 30 s, me sobra, y si algún día hiciera falta podría separar los módulos.

## Estructura del repositorio
```
anden/
├── backend/      Spring Boot 4 (Maven wrapper)
├── frontend/     React 19 + TypeScript + Vite, y la imagen que la sirve con Caddy
├── e2e/          Playwright y los feeds grabados que sirve WireMock
├── infra/        docker-compose de E2E y producción
├── docs/         este documento, fuentes de datos y capturas
├── compose.yaml  todo en un comando (docker compose up), o solo la base de datos para desarrollar
└── .github/      CI, releases, plantillas, Dependabot
```

## Módulos del backend (`dev.anden.*`)

| Módulo | Qué hace | Depende de |
|---|---|---|
| `gtfs.statics` | Descarga el GTFS una vez al día (con petición condicional), lo lee en streaming quedándose solo con la ventana de ayer, hoy y mañana, y lo carga con `COPY` en staging y un cambio atómico. También importa el trazado de las líneas, ya simplificado (D-023) | — |
| `gtfs.realtime` | Lee posiciones, retrasos y avisos cada 30 s, con `If-None-Match` y backoff por feed, y guarda una instantánea inmutable en memoria (D-015) | — |
| `live` | Une cada instantánea con los horarios (línea, destino, parada, hora prevista y retraso) en un `LiveState` inmutable (D-016). Calcula el recorrido de un viaje y el panel de salidas, con el retraso aplicado a las paradas siguientes (D-017) | `gtfs.*` |
| `punctuality` | Con cada `LiveState` apunta el retraso de cada tren en la parada en la que está, y se queda con la mejor observación (D-027). Agrega por la noche y guarda el detalle 30 días (D-028). Da los agregados de un rango de días por línea, estación, día de la semana y hora, y día a día (D-029) | `live` (y el estado del tren, que viene de `gtfs.realtime`) |
| `alerts` | Incidencias vigentes por núcleo, parada o línea. Junta los avisos duplicados y les pone nombre de línea y de parada una vez por instantánea (D-018) | `gtfs.*` |
| `api` | Controladores REST, flujo SSE (`/api/live/stream`) y OpenAPI | todos (solo lectura) |

## Flujo de datos
1. **A las 05:00 (hora de Madrid)**, y al arrancar si faltan datos, importo los horarios de la ventana de fechas.
2. **Cada 30 s** leo los 3 feeds (`RealtimeSnapshot`), los uno con los horarios (`LiveState`) y envío a cada cliente SSE los trenes de su núcleo.
3. **Con cada instantánea** guardo el retraso de cada tren en la parada en la que está: un upsert por fecha de servicio, viaje y parada que solo cambia la fila si la nueva observación es mejor (ha salido > parado > llegando). Repetir una instantánea no cambia nada.
4. **Cada noche, a las 04:30** (y al arrancar), agrego cada día pendiente por línea, estación y hora en `punctuality_daily`: las salidas vistas frente a las previstas y su retraso. Después borro las particiones de detalle de hace más de 30 días (D-028).

## Decisiones que marcan el diseño
- La base de datos es pequeña (los planes gratuitos dan 1 GB), así que importo una ventana de horarios y guardo agregados. Ver D-008 y D-009 en `DECISIONS.md`.
- Todo va en hora de Madrid (`Europe/Madrid`). Las horas GTFS pueden pasar de las 24:00 y las resuelvo respecto al mediodía de la fecha de servicio menos 12 h, como dice la especificación. Tengo tests para los cambios de hora.
- El tiempo real va por SSE y no por WebSocket: el flujo va en un solo sentido, funciona con HTTP normal y a través de proxies, y el navegador reconecta solo.
