# Registro de decisiones — anden

Cada decisión tiene fecha, contexto, opciones consideradas, decisión y consecuencias. No se borran: si una cambia, se añade otra que la sustituye y se marca la antigua como «Sustituida por D-xxx».

Estados: **Propuesta** (pendiente de confirmar) · **Aceptada** · **Sustituida**.

---

## D-001 · Ubicación y estructura de carpetas
- **Fecha:** 2026-12-07 · **Estado:** Aceptada
- **Contexto:** se empiezan proyectos de portafolio aparte de JobHunter.
- **Decisión:** todos los proyectos viven en `C:\Users\nac3k\DevProjects\<Proyecto>`, cada uno con su propio repositorio git. JobHunter se movió a `DevProjects\JobHunter`. Este proyecto se llama `Alpha` hasta que se elija qué construir; el nombre definitivo se decidirá en una entrada posterior (renombrar la carpeta y el repo de GitHub no afecta al historial).
- **Actualización (2026-12-07):** el proyecto se llama **anden**; la carpeta pasa a `DevProjects\anden` y el repositorio a `ImnotCarrot/anden`.

## D-002 · Flujo de ramas: GitHub Flow con PR obligatorio
- **Fecha:** 2026-12-07 · **Estado:** Aceptada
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
- **Fecha:** 2026-12-07 · **Estado:** Aceptada
- **Decisión:**
  - Formato `tipo(ámbito): resumen` en inglés, en imperativo, con un máximo de 72 caracteres. Tipos: `feat`, `fix`, `refactor`, `perf`, `test`, `docs`, `build`, `ci`, `chore`, `style`. Un cambio que rompa la compatibilidad se marca con `!` o con el pie `BREAKING CHANGE:`.
  - El cuerpo explica el **por qué** (el qué ya está en el diff).
  - Commits **atómicos**: un cambio lógico por commit, que compile y pase los tests por sí solo (permite usar `git bisect`). Código, tests y documentación de una misma funcionalidad van juntos.
  - Se valida en local con un hook `commit-msg` (commitlint + **lefthook**, elegido frente a husky porque es un único binario sin scripts de shell y funciona igual en Windows) y en el CI.
  - Nunca se suben secretos: `.env` en `.gitignore` y escaneo con gitleaks en el CI.
- **Consecuencias:** el changelog se genera solo (D-004) y el historial se puede leer como un diario técnico.

## D-004 · Versionado y releases
- **Fecha:** 2026-12-07 · **Estado:** Aceptada
- **Decisión:** SemVer, con `0.x` hasta que el MVP esté completo. **release-please** (GitHub Action) mantiene un PR de release con el `CHANGELOG.md` generado a partir de los commits; al integrarlo crea el tag `vX.Y.Z` y la GitHub Release. Hitos (milestones) de GitHub = fases del plan.

## D-005 · Configuración del repositorio
- **Fecha:** 2026-12-07 · **Estado:** Aceptada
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
- **Fecha:** 2026-12-07 · **Estado:** Aceptada
- **Contexto:** dudas entre la opción 5 (gastos compartidos offline-first, PWA + CRDT) y la 10 (transporte público en tiempo real con datos abiertos). La opción 1 (planificador de turnos) se aparcó: no hay datos reales públicos y su uso solo se puede demostrar con datos inventados.
- **Comprobación de fuentes para la opción 10** (peticiones reales del 2026-12-07; ver anexo).
- **Preferencia:** opción 10.
  - Datos reales, vivos las 24 h y verificados.
  - Su uso se demuestra abriendo la web.
  - Acumula un histórico propio de puntualidad que no existe en otro sitio.
  - La opción 5 tiene el mismo problema que la 1 (sin usuarios reales, la demo usa datos inventados) y más riesgo técnico.
- **Decisión:** opción 10, con el nombre **anden**. Se empieza solo con Renfe Cercanías (cubre toda España) y se amplía después a otros operadores (EMT Málaga, dBus).

## D-007 · Stack
- **Fecha:** 2026-12-07 · **Estado:** Aceptada (versión de Spring Boot sustituida por D-011)
- **Contexto:** el proyecto debe demostrar un nivel empleable en el mercado español. Ya conozco Java (DAM, PlayMatch).
- **Opciones:**
  - Backend: Java + Spring Boot, Kotlin + Spring Boot, Go.
  - Frontend: React, Angular, Vue.
- **Decisión:**
  - **Backend:** Java 21 + Spring Boot 3, con Maven wrapper (no exige instalar Maven) y virtual threads.
  - **Frontend:** React 19 + TypeScript + Vite, con TanStack Query, MapLibre GL (react-map-gl), Tailwind y Recharts.
  - **Tiempo real hacia el navegador:** Server-Sent Events.
- **Por qué:**
  - Java/Spring es lo más pedido en España (consultoras y producto).
  - React tiene el mejor ecosistema de mapas.
  - SSE basta para un flujo unidireccional y reconecta solo.
  - Go se descartó por ser un lenguaje nuevo y menos pedido para junior.
  - Angular, por tener menos envoltorios para mapas.
- **Consecuencias:** las versiones exactas se toman de start.spring.io y npm al crear cada proyecto, no de memoria.

## D-008 · PostgreSQL sin extensiones
- **Fecha:** 2026-12-07 · **Estado:** Aceptada
- **Contexto:** el despliegue será probablemente en un plan gratuito (D-010), y no todos ofrecen TimescaleDB o PostGIS.
- **Opciones:** PostgreSQL + TimescaleDB + PostGIS; PostgreSQL a secas.
- **Decisión:** PostgreSQL 17 sin extensiones. Migraciones con Flyway. El histórico usa **particionado nativo por día**. La geometría se resuelve en la aplicación y en MapLibre.
- **Consecuencias:** funciona en cualquier PostgreSQL gestionado. PostGIS queda como mejora opcional («trenes cerca de mí»).

## D-009 · Ventana de horarios y agregados para una base de datos pequeña
- **Fecha:** 2026-12-07 · **Estado:** Aceptada
- **Contexto:** el GTFS de Renfe pesa 300 MB descomprimido (1,8 M `stop_times`) porque cubre varias semanas con calendarios de un solo día. Las BD gratuitas tienen alrededor de 1 GB.
- **Decisión:**
  - Se importan solo los viajes de **ayer, hoy y mañana** (unos 150 k `stop_times`).
  - El detalle de puntualidad (una fila por tren y parada) se conserva **30 días** en particiones diarias.
  - Cada noche se agrega en `punctuality_daily` (línea × estación × hora × día), que se guarda para siempre.
- **Consecuencias:**
  - no se pueden consultar horarios de más allá de mañana (no es el objetivo);
  - el histórico agregado crece unos pocos MB al año;
  - borrar el detalle antiguo es un `DROP` de partición, instantáneo.

## D-010 · Despliegue
- **Fecha:** 2026-12-07 · **Estado:** Propuesta (se decide antes de la fase 5)
- **Contexto:** hace falta un proceso siempre encendido (lectura cada 30 s). Los planes gratuitos que se duermen sin tráfico rompen el histórico.
- **Opciones gratuitas:**
  - **Oracle Cloud Always Free:** VM ARM, 24/7. Pide tarjeta, recortó su cuota en 2026 y puede reclamar las VMs inactivas.
  - **Render free + Neon (1 GB) + Cloudflare Pages:** Render duerme a los 15 min y se mantiene despierto con un ping externo.
  - **PC propio o Raspberry Pi + Cloudflare Tunnel:** gratis, pero con huecos cuando está apagado.
  - **Google Cloud e2-micro:** 1 GB de RAM.
  - **Créditos de estudiante.**
  - Referencia de pago: VPS de ~4–5 €/mes.
- **Preferencia:** Oracle Always Free. Si no, Render + Neon + Cloudflare Pages.
- **Consecuencias para el diseño:** una sola imagen Docker configurable por variables de entorno; JVM ajustada para funcionar en 512 MB; BD pequeña (D-009).

## D-011 · Spring Boot 4.2 en lugar de 3
- **Fecha:** 2026-12-07 · **Estado:** Aceptada · **Sustituye a:** la versión de Spring Boot de D-007
- **Contexto:** D-007 decía «Spring Boot 3». Al generar el proyecto, start.spring.io ofrece 4.2.0 como versión por defecto, y las únicas alternativas son 4.1.x y 4.0.x. La rama 3.x ya no está.
- **Opciones:** Spring Boot 4.2.0; fijar a mano una 3.5.x.
- **Decisión:** **Spring Boot 4.2.0** (Spring Framework 7) con Java 21.
- **Por qué:** empezar un proyecto nuevo en una versión que ya no ofrece el generador oficial sería deuda desde el primer día. Java 21 sigue siendo LTS y está soportado.
- **Consecuencias:**
  - los starters de test van por módulo (`spring-boot-starter-webmvc-test`, `-jdbc-test`…), como impone Boot 4;
  - las librerías que dependen de Spring (springdoc) deben ser de su línea compatible con Boot 4.

## D-012 · Acceso a datos con Spring JDBC, sin JPA
- **Fecha:** 2026-12-07 · **Estado:** Aceptada
- **Contexto:** la carga diaria mete unos 150 k `stop_times` de golpe, y el resto son lecturas con joins y agregados (salidas de una estación, puntualidad por franja). No hay un modelo de dominio rico que se edite.
- **Opciones:** Spring Data JPA (Hibernate); Spring Data JDBC; Spring JDBC (`JdbcClient`) con SQL explícito.
- **Decisión:** **Spring JDBC con `JdbcClient`** y SQL a mano. La carga masiva usa `COPY` a través del `CopyManager` del driver de PostgreSQL. El esquema lo gestiona Flyway.
- **Por qué:**
  - `COPY` es mucho más rápido que los inserts por lotes de un ORM;
  - las consultas de puntualidad son SQL analítico (ventanas, `percentile_cont`) que un ORM no aporta nada para escribir;
  - sin caché de primer nivel ni carga perezosa, el consumo de memoria es predecible (D-010 pide 512 MB).
- **Consecuencias:** más SQL que mantener, cubierto con tests de integración contra PostgreSQL real (Testcontainers). Si en el futuro hubiera entidades editables (usuarios, favoritos), se reconsideraría.

## D-013 · Importación GTFS: FastCSV, COPY y tablas de staging
- **Fecha:** 2026-12-07 · **Estado:** Aceptada
- **Contexto:** cada día se lee un zip de 300 MB descomprimido (1,8 M `stop_times`) para quedarse con unos 110–180 k filas. Mientras tanto la API sigue sirviendo los horarios.
- **Opciones:**
  - Lectura CSV: parser propio (`split`), Apache Commons CSV, **FastCSV**.
  - Carga: inserts por lotes (`JdbcClient`), **`COPY` a tablas de staging y copia en una transacción**, renombrado de tablas.
- **Decisión:**
  - **FastCSV 4**: sin dependencias, en streaming y con soporte de comillas (un `split` se rompería con una coma dentro de un nombre).
  - El zip se lee con `ZipFile` (acceso aleatorio, sin descomprimir a disco), en este orden: `calendar` → `trips` → `stop_times`. Así se filtra por ventana sin depender del formato de los identificadores de Renfe.
  - **`COPY`** a tablas `*_staging` (`UNLOGGED`). Después, en una sola transacción, `TRUNCATE` de las tablas vivas, `INSERT … SELECT` desde staging, cálculo de `stop_nucleo` y registro en `feed_import`.
  - Las horas GTFS se guardan tal cual (`*_secs`) y además resueltas a `timestamptz` con la regla «mediodía menos 12 h», que cubre las horas de más de 24:00 y los cambios de hora.
- **Consecuencias:**
  - el GTFS real se importa en unos 2 s;
  - los lectores ven el horario anterior o el nuevo, nunca uno a medias (el `TRUNCATE` los bloquea durante el `INSERT`, menos de 1 s);
  - importar dos veces da el mismo resultado;
  - el renombrado de tablas sería más rápido, pero obliga a recrear índices y permisos: no compensa a este tamaño.

## D-014 · Convenciones de la API REST
- **Fecha:** 2026-12-07 · **Estado:** Aceptada
- **Contexto:** la API la consumirán el frontend (fase 3) y quien la explore desde el portafolio. Conviene fijar las convenciones antes del primer endpoint.
- **Decisión:**
  - Rutas bajo `/api`, en inglés y en plural (`/api/routes`, `/api/stops`). Excepción: `nucleos`, que es un término de Renfe sin buena traducción.
  - Respuestas con forma pública propia (records en `api`), que no exponen las filas de la BD. Los códigos GTFS se traducen a valores legibles (`route_type` 3 → `"mode": "bus"`, `wheelchair_boarding` → `accessible: true/false/null`) y los colores llevan `#`.
  - Errores en formato **Problem Details (RFC 9457)**: 400 si un parámetro está mal formado, 404 si el recurso no existe.
  - Documentación OpenAPI generada con **springdoc 3** (la línea compatible con Boot 4, D-011) en `/api/docs`, con Swagger UI en `/api/docs/ui`. La descripción incluye la atribución de Renfe Data.
- **Consecuencias:** el contrato queda documentado sin escribirlo a mano. Los tipos del frontend se podrán generar desde `/api/docs` (fase 3).

## D-015 · Lectura del tiempo real
- **Fecha:** 2026-12-07 · **Estado:** Aceptada
- **Contexto:** hay que leer tres feeds GTFS-RT cada 30 s sin pasarse del `max-age` de Renfe, y un feed caído no puede dejar sin datos a los demás ni a la web.
- **Opciones:**
  - Bindings: `com.google.transit:gtfs-realtime-bindings` (última versión de 2015), **`org.mobilitydata:gtfs-realtime-bindings`** (mantenido, protobuf 4) o generar las clases desde el `.proto`.
  - Programación: un `@Scheduled` cada 30 s para los tres feeds juntos; **un tic cada segundo que decide qué feed toca**.
  - Simulación en los tests: `HttpServer` del JDK (como en la fase 1) o **WireMock**.
- **Decisión:**
  - **MobilityData 0.2.0**: es el sucesor oficial y evita mantener un `.proto` y un plugin de compilación.
  - Cada feed tiene su propio calendario: se lee cada 30 s (o su `max-age`, si es mayor), con `If-None-Match`. Tras un fallo espera 1, 2, 4 y como máximo 5 min, y conserva sus últimos datos.
  - La instantánea (`RealtimeSnapshot`) es inmutable y se sustituye entera con una `AtomicReference`: los lectores (SSE, API) nunca ven un estado a medias ni necesitan bloqueos.
  - Solo se publica un evento (`RealtimeSnapshotUpdated`) cuando llegan datos nuevos, no con cada 304.
  - Los tipos de protobuf no salen del módulo `gtfs.realtime`: el resto usa records.
  - **WireMock 3.13 (standalone)** sirve los `.pb` reales grabados. La variante standalone lleva Jetty sombreado y no choca con el de Spring Boot 4.
- **Consecuencias:**
  - el estado de cada feed (`FeedStatus`: última lectura, fallos seguidos, último error) queda listo para el health de #5;
  - el tic de 1 s cuesta una comparación de fechas cuando no toca leer;
  - los tests cubren 304, `max-age`, errores, timeouts y cuerpos que no son GTFS-RT sin salir a la red.

## D-016 · Estado en vivo por SSE
- **Fecha:** 2026-12-07 · **Estado:** Aceptada
- **Contexto:** el mapa (fase 3) necesita los trenes de un núcleo, o de toda España, actualizados cada 30 s. D-007 ya eligió SSE; falta fijar qué se envía y cómo se gestionan las conexiones.
- **Opciones:**
  - Contenido: **el estado completo en cada evento** o solo los cambios (altas, bajas y movimientos).
  - Unión con los horarios: consultar la BD en cada petición o **una vez por instantánea**, compartida por todos los clientes.
- **Decisión:**
  - El módulo `live` une cada instantánea nueva con los horarios en **una sola consulta** (unos 14 ms con 400 trenes reales) y guarda un `LiveState` inmutable. El módulo `api` solo filtra por núcleo y lo envía.
  - Cada evento `snapshot` lleva **el estado completo** del núcleo pedido: Madrid son unos 100 trenes y toda España unos 80 KB cada 30 s. El cliente no tiene que reconstruir nada, y una reconexión no pierde información. Los cambios incrementales quedan como mejora si el tamaño llegara a importar.
  - Al conectar se envía el estado actual. Cada suscriptor recuerda el último que recibió, para no mandar uno más antiguo si se cruza con una actualización.
  - Un comentario `ping` cada 15 s evita que los proxies corten la conexión y detecta los clientes que se han ido. Las conexiones caducan a los 30 min y el navegador (`EventSource`) reconecta solo.
  - Cada envío va en su propio hilo virtual: un cliente lento no retrasa a los demás.
  - El destino es el nombre de la última parada del viaje, porque Renfe deja vacío `trip_headsign` (solo 10 de 8 609 viajes lo traen).
  - `GET /api/live` devuelve el mismo cuerpo en JSON normal, para clientes sin SSE y para probar la API.
- **Consecuencias:**
  - la carga en la BD no depende del número de clientes;
  - si la consulta de horarios falla, se sigue sirviendo el estado anterior;
  - un tren que no está en los horarios importados se muestra igualmente, sin línea ni hora prevista, con el núcleo sacado de su `trip_id`.

## D-017 · Retrasos por parada y panel de salidas
- **Fecha:** 2026-12-07 · **Estado:** Aceptada
- **Contexto:** el recorrido de un tren y el panel de una estación necesitan la hora estimada en cada parada, pero Renfe solo predice la **próxima** parada de cada tren (más un retraso global del viaje) y no dice a qué hora salió de las anteriores.
- **Opciones:**
  - Mostrar el retraso solo en la próxima parada.
  - **Aplicar ese retraso a todas las paradas siguientes**.
  - Estimar cómo se recupera o se acumula el retraso (modelo propio).
- **Decisión:**
  - El retraso de la próxima parada (o, si no hay, el del viaje) se aplica a esa parada y a las siguientes. Es lo que hacen los paneles de las propias estaciones y no inventa datos.
  - Las paradas ya pasadas se marcan como `passed` y **no llevan retraso**: el feed no dice cuándo salió el tren, y poner uno sería desnaturalizar la información (condición de Renfe Data).
  - Para saber qué paradas se han pasado, se usa la posición del tren. Si no hay, la parada que predice el `TripUpdate`, y si tampoco, el reloj.
  - El panel de salidas busca desde 2 h antes hasta 3 h después, **ordena por hora estimada** y quita los trenes cuya hora estimada ya pasó: un tren con retraso sigue en el panel hasta que sale. Los cancelados se muestran hasta su hora prevista.
  - Un retraso `null` significa «Renfe no informa todavía» (normalmente, trenes que aún no han salido), distinto de `0` («en hora»).
  - El #17 se reparte en dos PRs: viajes y salidas, por un lado, e incidencias, por otro, para mantener cada uno revisable (D-002).
- **Consecuencias:**
  - la hora estimada de las paradas lejanas es optimista o pesimista según el tren recupere o pierda tiempo; la web lo presentará como estimación;
  - el histórico de puntualidad (fase 4) no usa estas estimaciones, sino los retrasos observados al pasar por cada parada.

## D-018 · Incidencias
- **Fecha:** 2026-12-09 · **Estado:** Aceptada
- **Contexto:** el panel de estación y el del tren (fase 3) deben mostrar los avisos de Renfe. En el feed real (ver `docs/DATA_SOURCES.md`) cada aviso va ligado a **rutas** (una por sentido o ramal: `10T0017C5` y `10T0018C5` son la C5) o a **paradas**, nunca a las dos; algunos avisos llegan **duplicados** con el mismo id y rutas distintas; y unas pocas rutas no están en los horarios.
- **Opciones:**
  - Resolver nombres y colores en cada petición o **una vez por instantánea**, como el estado en vivo (D-016).
  - Para una estación: solo los avisos de esa parada o **también los de las líneas que paran en ella**.
  - Texto: limpiarlo (quitar etiquetas como `#MadC5`, separar el euskera del español) o **dejarlo tal cual**.
- **Decisión:**
  - Módulo `alerts`: con cada instantánea nueva junta los duplicados por id, agrupa las rutas en **líneas** (núcleo + nombre corto, con su color) y pone nombre y núcleos a las paradas. El resultado (`AlertBoard`) es inmutable y lo comparten todas las peticiones.
  - Si una ruta no está en los horarios, la línea se deduce de su id (`núcleo + T + 4 dígitos + nombre`, que cumplen las 281 rutas del GTFS), sin color.
  - Si el aviso empieza en el futuro o ya terminó, se descarta al leerlo, no al construirlo: así no hay que reconstruir nada cuando llega su hora.
  - `GET /api/alerts` con filtros combinables `nucleo`, `stop` y `route`. Con `stop` se incluyen los avisos de las rutas que paran allí: una avería en la C5 importa en Atocha aunque Renfe no nombre Atocha.
  - El texto se publica **tal como lo da Renfe** (condición de no desnaturalizar). Causa y efecto, si llegan, en minúsculas (`modified_service`), como el resto de códigos de la API (D-014).
- **Consecuencias:**
  - en Rodalies, un aviso que nombra las 100 rutas aparece en todas las estaciones: es lo que publica Renfe;
  - la web tendrá que presentar bien textos con etiquetas y en dos idiomas;
  - el filtro por estación hace una consulta indexada (`stop_time` por `stop_id`) en cada petición.

## D-019 · Salud y métricas de los feeds
- **Fecha:** 2026-12-09 · **Estado:** Aceptada
- **Contexto:** Renfe no garantiza que los feeds estén siempre disponibles, y el lector conserva los últimos datos cuando uno falla (D-015). La API sigue respondiendo, pero con trenes que pueden estar desfasados. Hace falta verlo desde fuera, tanto para el despliegue (fase 5) como para avisar en la web.
- **Opciones:**
  - Salud: `DOWN` cuando un feed falla; **un estado propio `DEGRADED`** que siga respondiendo 200.
  - Cuándo un feed está mal: por fallos seguidos o **por la antigüedad de sus datos**.
  - Métricas: solo `/actuator/metrics` o añadir ya Prometheus.
- **Decisión:**
  - Componente `realtime` en `/actuator/health`, con el detalle de cada feed (antigüedad, última lectura, entidades, fallos seguidos y último error). Pasa a **`DEGRADED`** si los datos de algún feed tienen más de 5 minutos (`anden.realtime.stale-after`), contando desde la marca de tiempo que pone Renfe. Si un feed responde 304 indefinidamente, también acaba en `DEGRADED`, porque sus datos no se renuevan.
  - `DEGRADED` responde **200** y va entre `DOWN` y `UP`: con `DOWN`, un balanceador sacaría de servicio una API que sigue siendo útil. Las sondas de liveness y readiness no lo tienen en cuenta.
  - Antes de la primera lectura hay 5 minutos de margen desde el arranque. Con el sondeo desactivado (tests), el componente es `UNKNOWN` y no afecta al estado general.
  - Métricas con Micrometer: `anden.realtime.reads` (lecturas por feed y resultado: `modified`, `not_modified` o `error`), `anden.realtime.feed.age`, `.entities` y `.failures` por feed, y `anden.gtfs.import` (duración) y `anden.gtfs.import.failures` para los horarios.
  - Sin Prometheus de momento: no hay nada que lo lea. Se añadirá con el despliegue si hace falta.
  - Los detalles de la salud son públicos (`show-details: always`): no contienen secretos y sirven para enseñar el estado de los datos.
- **Consecuencias:**
  - la web podrá avisar de que los datos están desfasados leyendo el mismo estado;
  - un aviso de Renfe que no cambia no cuenta como desfasado, porque Renfe regenera los tres feeds cada pocos segundos aunque su contenido sea el mismo.

## D-020 · Token propio para release-please
- **Fecha:** 2026-12-09 · **Estado:** Aceptada
- **Contexto:** release-please (D-004) abría su PR con el `GITHUB_TOKEN` del workflow, y GitHub no lanza workflows por lo que hace ese token. El PR de la release se quedaba sin CI, y la regla de `main` exige que pase, así que no se podía integrar.
- **Opciones:**
  - **Un token *fine-grained* propio para release-please.**
  - Dejar que los administradores se salten la regla: deja `main` sin protección para quien integra.
  - Cerrar y reabrir el PR a mano en cada release para que se lance el CI: fácil de olvidar.
- **Decisión:** token *fine-grained* `anden-release-please`, limitado a este repositorio, con permisos de lectura y escritura en *Contents*, *Pull requests* e *Issues*. Se guarda como el secreto `RELEASE_PLEASE_TOKEN`.
- **Consecuencias:**
  - el PR de la release pasa el mismo CI que el resto y se integra igual;
  - el token caduca al año (diciembre de 2027) y hay que renovarlo. Si caduca, el workflow de release falla y se ve en Actions.

## D-021 · Herramientas del frontend
- **Fecha:** 2026-12-09 · **Estado:** Aceptada
- **Contexto:** empieza la fase 3. D-007 fijó React 19, TypeScript, Vite, TanStack Query y Tailwind. Falta elegir el resto: router, linter, formateador y cómo probar sin red. La plantilla oficial de Vite (`create-vite` 9.4) ya trae **TypeScript 7** y **oxlint** en lugar de ESLint.
- **Opciones:**
  - Linter: ESLint con typescript-eslint, o **oxlint**. typescript-eslint 8.75 solo admite TypeScript hasta la 6.0, así que con ESLint habría que bajar a TypeScript 6.
  - Router: **React Router** (modo librería) o TanStack Router.
  - Tests: Vitest con **MSW** o simulando `fetch` a mano.
- **Decisión:**
  - **TypeScript 7** en modo estricto (más `noUncheckedIndexedAccess`) y **oxlint** con los avisos tratados como errores. Si typescript-eslint admite TypeScript 7 y oxlint se queda corto, se reconsidera.
  - **Prettier**, con el plugin de Tailwind para ordenar las clases.
  - **React Router** en modo librería (`createBrowserRouter`): es lo más conocido y la app tiene pocas rutas. Sin SSR, porque la API ya da los datos y la web es una SPA.
  - **Tailwind 4** con su plugin de Vite, sin fichero de configuración.
  - **Vitest + Testing Library + MSW**: los tests montan la app entera con un router en memoria y MSW responde a `/api`. Una petición sin handler hace fallar el test, igual que en el backend no se sale a la red.
  - En desarrollo, Vite redirige `/api` y `/actuator` al backend (`:8080`): el navegador ve un solo origen, como en producción, y no hace falta CORS.
  - Los tipos de la API se escriben a mano de momento. Se generarán desde `/api/docs` (D-014) cuando haya más endpoints en uso.
- **Consecuencias:**
  - el CI tiene un job `Frontend` (formato, lint, tipos, build y tests con cobertura) que pasa a ser obligatorio en `main`;
  - oxlint no tiene todas las reglas de ESLint, aunque sí las de React y hooks que importan aquí.

## D-022 · Mapa en vivo
- **Fecha:** 2026-12-09 · **Estado:** Aceptada
- **Contexto:** el #7 pide un mapa con los trenes de un núcleo, coloreados según el retraso, el trazado de las líneas y un panel con la información del tren. D-007 eligió MapLibre GL (react-map-gl). Hacen falta teselas gratuitas y un criterio para los colores. Los trazados exigen importar `shapes.txt`, que hoy no se importa (D-013).
- **Opciones:**
  - Teselas: **OpenFreeMap** (sin clave ni límites), MapTiler (clave y cuota gratuita), CARTO (solo uso no comercial en su plan gratuito) o servirlas uno mismo.
  - Trenes en el mapa: un `Marker` de React por tren, o **una capa `circle` de MapLibre con GeoJSON**.
  - Datos: consultar `/api/live` cada 30 s, o **el flujo SSE** (D-016).
- **Decisión:**
  - **OpenFreeMap** con el estilo `positron`, claro y apagado para que destaquen los trenes. Condiciones en `docs/DATA_SOURCES.md`. El estilo pone los nombres en inglés (`name_en`): la web lo descarga y lo cambia por `name:es`, que también traen las teselas. Si no puede leerlo, usa el original.
  - **Una capa `circle`**: con 130 trenes en Rodalies, cientos de marcadores DOM se notan al mover el mapa, y una capa de MapLibre se pinta en WebGL. El relleno indica el retraso y el borde, el color de la línea.
  - Colores del retraso: en hora (menos de 1 min, adelantos incluidos), de 1 a 5 min, más de 5 min, sin datos (`delay` nulo) y cancelado. «Sin datos» es distinto de «en hora» (D-017).
  - **SSE con `EventSource`**: al cambiar de núcleo se cierra el flujo y se abre otro. Mientras el navegador reconecta se mantienen los últimos datos, y la cabecera dice de qué hora son.
  - El núcleo y el tren seleccionado van en la URL (`?nucleo=51&tren=…`): se pueden compartir y el botón «atrás» funciona. Por defecto, Madrid.
  - El mapa se encuadra con las estaciones del núcleo (`/api/stops`), sin coordenadas escritas a mano.
  - MapLibre se carga aparte (`lazy`), porque ocupa 1,1 MB de los 1,5 MB del build. Se le indica dónde está su *worker* (prop `workerUrl`), porque lo busca junto a su propio módulo y Vite lo sirve desde otro sitio.
  - El #7 se reparte en dos PRs, como el #17 (D-017): primero el mapa, los trenes y el panel; después los trazados, que necesitan backend.
- **Consecuencias:**
  - en los tests (jsdom no tiene WebGL), el mapa se sustituye por una lista de trenes. El mapa de verdad lo cubrirán los E2E (#9);
  - si OpenFreeMap deja de funcionar, la web sigue mostrando los datos sin el mapa base y basta con cambiar la URL del estilo. Su instancia pública no tiene SLA.

## D-023 · Trazado de las líneas
- **Fecha:** 2026-12-09 · **Estado:** Aceptada
- **Contexto:** segunda parte del #7 (D-022). El GTFS trae `shapes.txt` (144 trazados y 123 734 puntos, 4,2 MB), que hasta ahora no se importaba. Lo que dice el feed real está en `docs/DATA_SOURCES.md`. Lo importante: cada ruta usa un solo trazado, cada trazado es de una sola línea, y los 72 `X_INV` son exactamente el mismo recorrido que `X` en sentido contrario.
- **Opciones:**
  - Guardar todos los puntos y simplificarlos en cada petición, o **simplificarlos al importar**.
  - Dibujar los dos sentidos o **uno por línea**.
  - Formato: un JSON propio o **GeoJSON**.
- **Decisión:**
  - Se importan solo los trazados de los viajes de la ventana (D-009), simplificados con **Douglas-Peucker a 10 m**. En el mapa de un núcleo, 10 m quedan por debajo de un píxel. Resultado real: 133 trazados y 22 393 puntos (un 82 % menos), 2,4 MB en la BD. Va en la misma carga y en la misma transacción que el resto de horarios (D-013).
  - La simplificación se hace en Java (`Polyline`), con una proyección equirectangular, porque la BD no tiene PostGIS (D-008).
  - `GET /api/shapes?nucleo=` devuelve **GeoJSON** (`FeatureCollection` de `LineString`): MapLibre lo dibuja tal cual. Cada línea lleva su nombre y su color.
  - Si se usan tanto `X` como `X_INV`, se omite `X_INV`. Solo se dibuja un sentido por línea.
  - En el mapa, las líneas van debajo de los trenes, semitransparentes y con el color de cada una.
- **Consecuencias:**
  - el trazado de Madrid ocupa 44 KB (12 KB con gzip) y el de Rodalies, 97 KB;
  - 68 viajes de la ventana no tienen trazado (2 líneas): esas líneas no se dibujan, pero sus trenes sí aparecen;
  - si Renfe cambiara el convenio de `_INV`, se dibujarían los dos sentidos uno encima del otro, sin más consecuencias.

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
