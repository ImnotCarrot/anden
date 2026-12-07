# Registro de decisiones — Alpha (nombre provisional)

Cada decisión tiene fecha, contexto, opciones consideradas, decisión y consecuencias. No se borran: si una cambia, se añade otra que la sustituye y se marca la antigua como «Sustituida por D-xxx».

Estados: **Propuesta** (pendiente de confirmar) · **Aceptada** · **Sustituida**.

---

## D-001 · Ubicación y estructura de carpetas
- **Fecha:** 2026-12-07 · **Estado:** Aceptada
- **Contexto:** se empiezan proyectos de portafolio aparte de JobHunter.
- **Decisión:** todos los proyectos viven en `C:\Users\nac3k\DevProjects\<Proyecto>`, cada uno con su propio repositorio git. JobHunter se movió a `DevProjects\JobHunter`. Este proyecto se llama `Alpha` hasta que se elija qué construir; el nombre definitivo se decidirá en una entrada posterior (renombrar la carpeta y el repo de GitHub no afecta al historial).

## D-002 · Flujo de ramas: GitHub Flow con PR obligatorio
- **Fecha:** 2026-12-07 · **Estado:** Propuesta
- **Contexto:** el historial de git es parte del portafolio: quien lo revise debe ver cómo se construyó el proyecto, no un único commit gigante.
- **Opciones:**
  - Git Flow (`develop`, `release/*`, `hotfix/*`): demasiada ceremonia para una sola persona.
  - Commits directos a `main`: no deja rastro de revisión ni de CI por cambio.
  - **GitHub Flow**: `main` siempre desplegable y ramas cortas por cambio que entran por pull request.
- **Decisión:** GitHub Flow.
  - Ramas `tipo/descripcion-corta` (`feat/gtfs-static-import`, `fix/delay-timezone`, `docs/adr-storage`, `chore/ci-cache`), de horas o pocos días.
  - Cada rama se cierra con un **PR** que tenga descripción (qué, por qué, cómo probarlo, capturas si hay UI) y que enlace su issue (`Closes #12`).
  - Integración con **«Rebase and merge»**: `main` queda lineal y conserva los commits pequeños de cada PR. Antes del PR se limpia la rama con `git rebase -i main` (squash de los «wip»).
  - Protección de `main` en GitHub: PR obligatorio, CI en verde, historial lineal, sin force-push.
- **Consecuencias:** cada funcionalidad tiene issue → rama → PR → CI → merge, todo visible en GitHub. Un PR equivale a un cambio revisable (objetivo: menos de 400 líneas).

## D-003 · Commits: Conventional Commits
- **Fecha:** 2026-12-07 · **Estado:** Propuesta
- **Decisión:**
  - Formato `tipo(ámbito): resumen` en inglés, en imperativo, con un máximo de 72 caracteres. Tipos: `feat`, `fix`, `refactor`, `perf`, `test`, `docs`, `build`, `ci`, `chore`, `style`. Un cambio que rompa la compatibilidad se marca con `!` o con el pie `BREAKING CHANGE:`.
  - El cuerpo explica el **por qué** (el qué ya está en el diff).
  - Commits **atómicos**: un cambio lógico por commit, que compile y pase los tests por sí solo (permite usar `git bisect`). Código, tests y documentación de una misma funcionalidad van juntos.
  - Se valida en local con un hook `commit-msg` (commitlint mediante lefthook o husky) y en el CI.
  - Nunca se suben secretos: `.env` en `.gitignore` y escaneo con gitleaks en el CI.
- **Consecuencias:** el changelog se genera solo (D-004) y el historial se puede leer como un diario técnico.

## D-004 · Versionado y releases
- **Fecha:** 2026-12-07 · **Estado:** Propuesta
- **Decisión:** SemVer, con `0.x` hasta que el MVP esté completo. **release-please** (GitHub Action) mantiene un PR de release con el `CHANGELOG.md` generado a partir de los commits; al integrarlo crea el tag `vX.Y.Z` y la GitHub Release. Hitos (milestones) de GitHub = fases del plan.

## D-005 · Configuración del repositorio
- **Fecha:** 2026-12-07 · **Estado:** Propuesta
- **Decisión:**
  - Repositorio **público** en GitHub, licencia MIT.
  - `README.md` con: demo en vivo, capturas o GIF, qué problema resuelve, arquitectura (diagrama), stack, cómo ejecutarlo en un comando (`docker compose up`) y decisiones clave (enlace a este fichero).
  - `.gitattributes` con `* text=auto eol=lf`, porque se desarrolla en Windows y se despliega en Linux, y `.editorconfig`.
  - Plantillas de issue (bug o funcionalidad) y de PR en `.github/`.
  - Dependabot (o Renovate) para las dependencias.
  - CI en GitHub Actions en cada PR: lint, tests (unitarios, de integración con Testcontainers, e2e con Playwright), build de las imágenes Docker y gitleaks.
  - **Issues y tablero (GitHub Projects)**: la planificación también queda a la vista.
  - Commits firmados (SSH signing), opcional pero recomendable: GitHub los marca como «Verified».
- **Consecuencias:** el repositorio demuestra prácticas de equipo profesional aunque lo mantenga una sola persona.

## D-006 · Qué proyecto construir
- **Fecha:** 2026-12-07 · **Estado:** Propuesta (pendiente de elección)
- **Contexto:** dudas entre la opción 5 (gastos compartidos offline-first, PWA + CRDT) y la 10 (transporte público en tiempo real con datos abiertos). La opción 1 (planificador de turnos) se aparcó: no hay datos reales públicos y su uso solo se puede demostrar con datos inventados.
- **Comprobación de fuentes para la opción 10** (peticiones reales del 2026-12-07; ver anexo).
- **Preferencia:** opción 10.
  - Datos reales, vivos las 24 h y verificados.
  - Su uso se demuestra abriendo la web.
  - Acumula un histórico propio de puntualidad que no existe en otro sitio.
  - La opción 5 tiene el mismo problema que la 1 (sin usuarios reales, la demo usa datos inventados) y más riesgo técnico.
- **Decisión final:** _pendiente._

---

## Anexo A · Disponibilidad de datos abiertos de transporte (verificado 2026-12-07)

User-Agent identificable, sin claves. «Tamaño» = respuesta descargada en ese momento.

| Fuente | Endpoint | Resultado | Notas |
|---|---|---|---|
| Renfe Cercanías — posiciones (GTFS-RT) | `https://gtfsrt.renfe.com/vehicle_positions.pb` (y `.json`) | 200, ~35 KB pb / ~157 KB json | **407 trenes** en toda España; datos de hace **6 s**; `Cache-Control: max-age=30`. Incluye los núcleos de Murcia/Alicante |
| Renfe Cercanías — retrasos (GTFS-RT) | `https://gtfsrt.renfe.com/trip_updates.pb` | 200, ~29 KB | Necesario para calcular la puntualidad |
| Renfe Cercanías — avisos (GTFS-RT) | `https://gtfsrt.renfe.com/alerts.pb` | 200, ~31 KB | Incidencias |
| Renfe Cercanías — horarios (GTFS) | `https://ssl.renfe.com/ftransit/Fichero_CER_FOMENTO/fomento_transit.zip` | 200, zip | Hay quejas de que faltan trenes de Rodalies (RG1, RT2) |
| EMT Málaga — posiciones (GTFS-RT) | `https://gtfs.emtmalaga.es/GTFSRTapi/api/vehicleposition` | 200, ~12 KB | Sin token |
| EMT Málaga — retrasos (GTFS-RT) | `https://gtfs.emtmalaga.es/GTFSRTapi/api/tripupdate` | 200, ~34 KB | Sin token |
| EMT Málaga — horarios (GTFS) | `https://gtfs.emtmalaga.es/GTFS/google_transit.zip` | 200, 6,7 MB | |
| Málaga — posiciones (CSV municipal) | `datosabiertos.malaga.eu/…/lineasyubicaciones.csv` | 200, se actualiza cada minuto | CC BY 4.0. Alternativa sencilla |
| dBus Donostia — posiciones (GTFS-RT) | `opendata.euskadi.eus/transport/moveuskadi/dbus/gtfsrt_dbus_vehicle_positions.pb` | 200 (redirige a S3), ~8 KB | robots.txt no lo veta |
| Bilbobus — posiciones | misma ruta con `bilbobus` | 200 pero **0 bytes** | Vacío en ese momento: no fiable |
| Bizkaibus — posiciones | misma ruta con `bizkaibus` | **403** | No disponible |
| Murcia ciudad (bus y tranvía) | NAP (`nap.transportes.gob.es`) | Solo horarios (GTFS estático), con registro | **Sin tiempo real público** |

Pendiente antes de implementar:
- leer y anotar la licencia y las condiciones de uso de Renfe Data y de EMT Málaga (los catálogos indican CC BY 4.0: hay que citar la fuente);
- el `robots.txt` de `gtfsrt.renfe.com` devuelve una página de «Request Rejected» de su cortafuegos, no un robots.txt real.

Ritmo de consulta: uno cada 30 s como máximo, que es lo que indica la propia caché de Renfe.

Fuentes consultadas: data.renfe.com (dataset «Ubicación de los vehículos», GTFS-RT), mobilitydatabase.org, transit.land, datosabiertos.malaga.eu, opendata.euskadi.eus, pysae.com (artículo sobre GTFS-RT en España).
