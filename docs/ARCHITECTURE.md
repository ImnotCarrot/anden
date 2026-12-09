# Arquitectura

Monolito modular: un único servicio Spring Boot con módulos de límites claros (comprobados con ArchUnit), una base de datos PostgreSQL y una SPA en React. Es suficiente para la carga real (~400 trenes y un sondeo cada 30 s), y los módulos podrían separarse si hiciera falta.

## Estructura del repositorio
```
anden/
├── backend/      Spring Boot 4 (Maven wrapper)
├── frontend/     React 19 + TypeScript + Vite
├── infra/        docker-compose (desarrollo y producción), proxy inverso
├── docs/         este documento, fuentes de datos, diagramas
└── .github/      CI, releases, plantillas, Dependabot
```

## Módulos del backend (`dev.anden.*`)

| Módulo | Responsabilidad | Depende de |
|---|---|---|
| `gtfs.statics` | Descarga diaria del GTFS (condicional), lectura en streaming, **solo la ventana ayer/hoy/mañana**, carga con `COPY` en staging y cambio atómico; trazados de las líneas simplificados al importar (D-023) | — |
| `gtfs.realtime` | Lectura de posiciones, retrasos y avisos cada 30 s, con `If-None-Match` y backoff por feed; instantánea inmutable en memoria (D-015) | — |
| `live` | Une cada instantánea con los horarios (línea, destino, parada, hora prevista y retraso) en un `LiveState` inmutable (D-016); recorrido de un viaje y panel de salidas con el retraso aplicado a las paradas siguientes (D-017) | `gtfs.*` |
| `punctuality` | Registra una observación cuando un tren pasa por una parada; agregación nocturna; conservación de 30 días del detalle | `gtfs.*` |
| `alerts` | Incidencias vigentes por núcleo, parada o línea: une los avisos duplicados y les pone nombre de línea y de parada una vez por instantánea (D-018) | `gtfs.*` |
| `api` | Controladores REST, flujo SSE (`/api/live/stream`) y OpenAPI | todos (solo lectura) |

## Flujo de datos
1. **05:00 Europe/Madrid** (y al arrancar si faltan datos): importar horarios de la ventana de fechas.
2. **Cada 30 s**: leer los 3 feeds (`RealtimeSnapshot`), unirlos con los horarios (`LiveState`) y enviar a cada cliente SSE los trenes de su núcleo.
3. **En cada instantánea**: detectar las paradas por las que acaba de pasar cada tren y registrar su retraso (upsert idempotente por fecha de servicio, viaje y parada).
4. **Cada noche**: agregar el día anterior por línea, estación y hora en `punctuality_daily` y borrar las particiones de detalle de más de 30 días.

## Decisiones que condicionan el diseño
- Base de datos pequeña (planes gratuitos de 1 GB): ventana de horarios y agregados. Ver D-008 y D-009 en `DECISIONS.md`.
- Tiempo: todo en `Europe/Madrid`. Las horas GTFS pueden superar las 24:00 y se resuelven respecto al mediodía de la fecha de servicio menos 12 h (regla de la especificación), con tests para los cambios de hora.
- Tiempo real por **SSE** y no WebSocket: el flujo es unidireccional, funciona con HTTP normal y proxies, y el navegador reconecta solo.
