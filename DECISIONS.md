# Registro de decisiones — anden

Aquí apunto cada decisión técnica con su fecha, el contexto, las opciones que barajé, lo que elegí y lo que implica. No borro ninguna: si cambio de idea, añado otra entrada que la sustituye y marco la antigua como «Sustituida por D-xxx».

Estados: **Propuesta** (aún sin confirmar) · **Aceptada** · **Sustituida**.

---

## D-001 · Ubicación y estructura de carpetas
- **Fecha:** 2026-12-07 · **Estado:** Aceptada
- **Contexto:** empiezo proyectos de portafolio aparte de JobHunter.
- **Decisión:** todos mis proyectos viven en `C:\Users\nac3k\DevProjects\<Proyecto>`, cada uno con su repositorio. Moví JobHunter a `DevProjects\JobHunter`. Este lo llamé `Alpha` hasta tener claro qué iba a construir; el nombre definitivo lo decidiría más adelante (renombrar la carpeta y el repo de GitHub no afecta al historial).
- **Actualización (2026-12-07):** el proyecto se llama **anden**. La carpeta pasa a `DevProjects\anden` y el repositorio a `ImnotCarrot/anden`.

## D-002 · Flujo de ramas: GitHub Flow con PR obligatorio
- **Fecha:** 2026-12-07 · **Estado:** Aceptada
- **Contexto:** el historial de git forma parte del portafolio. Quiero que quien lo mire vea cómo fui construyendo el proyecto, y no un único commit gigante.
- **Opciones:**
  - Git Flow (`develop`, `release/*`, `hotfix/*`): demasiada ceremonia para una sola persona.
  - Commits directos a `main`: no queda rastro de revisión ni de CI por cambio.
  - GitHub Flow: `main` siempre desplegable y ramas cortas que entran por pull request.
- **Decisión:** GitHub Flow.
  - Ramas `tipo/descripcion-corta` (`feat/gtfs-static-import`, `fix/delay-timezone`, `docs/adr-storage`, `chore/ci-cache`) que duran horas o pocos días.
  - Cada rama acaba en un PR con descripción (qué, por qué, cómo probarlo y capturas si toca la interfaz) que enlaza su issue (`Closes #12`).
  - Integro con «Rebase and merge», así `main` queda lineal y conserva los commits pequeños de cada PR. Antes de abrir el PR limpio la rama con `git rebase -i main` (junto los «wip»).
  - `main` está protegida en GitHub: PR obligatorio, CI en verde, historial lineal y sin force-push.
- **Consecuencias:** cada funcionalidad pasa por issue → rama → PR → CI → merge, y todo se ve en GitHub. Intento que cada PR sea un cambio revisable de menos de 400 líneas.

## D-003 · Commits: Conventional Commits
- **Fecha:** 2026-12-07 · **Estado:** Aceptada
- **Decisión:**
  - Formato `tipo(ámbito): resumen`, en inglés, en imperativo y con 72 caracteres como mucho. Tipos: `feat`, `fix`, `refactor`, `perf`, `test`, `docs`, `build`, `ci`, `chore` y `style`. Si un cambio rompe la compatibilidad, lo marco con `!` o con el pie `BREAKING CHANGE:`.
  - En el cuerpo explico el porqué; el qué ya está en el diff.
  - Commits atómicos: un cambio lógico por commit, que compile y pase los tests por sí solo, para poder usar `git bisect`. El código, los tests y la documentación de una misma funcionalidad van juntos.
  - Lo valido en local con un hook `commit-msg` (commitlint + lefthook) y también en el CI. Elegí lefthook en vez de husky porque es un único binario, no necesita scripts de shell y funciona igual en Windows.
  - Nunca subo secretos: `.env` está en `.gitignore` y el CI pasa gitleaks.
- **Consecuencias:** el changelog sale solo (D-004) y el historial se puede leer como un diario técnico.

## D-004 · Versionado y releases
- **Fecha:** 2026-12-07 · **Estado:** Aceptada
- **Decisión:** uso SemVer y me quedo en `0.x` hasta terminar el MVP. release-please (una GitHub Action) mantiene un PR de release con el `CHANGELOG.md` generado a partir de los commits; cuando lo integro, crea la etiqueta `vX.Y.Z` y la release en GitHub. Cada fase del plan es un milestone de GitHub.

## D-005 · Configuración del repositorio
- **Fecha:** 2026-12-07 · **Estado:** Aceptada
- **Decisión:**
  - Repositorio público en GitHub, con licencia MIT.
  - Un `README.md` con la demo, capturas o un GIF, qué problema resuelve, la arquitectura en un diagrama, el stack, cómo arrancarlo con un comando (`docker compose up`) y las decisiones clave (enlace a este fichero).
  - `.gitattributes` con `* text=auto eol=lf`, porque desarrollo en Windows y despliego en Linux, y un `.editorconfig`.
  - Plantillas de issue (bug o funcionalidad) y de PR en `.github/`.
  - Dependabot (o Renovate) para las dependencias.
  - CI en GitHub Actions en cada PR: lint, tests (unitarios, de integración con Testcontainers y e2e con Playwright), build de las imágenes Docker y gitleaks.
  - Issues y un tablero de GitHub Projects, para que la planificación también esté a la vista.
  - Commits firmados con SSH, que GitHub marca como «Verified». Es opcional, pero me parece buena idea.
- **Consecuencias:** aunque lo mantenga yo solo, el repo trabaja como lo haría un equipo.

## D-006 · Qué proyecto construir
- **Fecha:** 2026-12-07 · **Estado:** Aceptada
- **Contexto:** dudaba entre la opción 5 (gastos compartidos offline-first, PWA + CRDT) y la 10 (transporte público en tiempo real con datos abiertos). La 1 (planificador de turnos) la aparqué: no hay datos reales públicos y solo podría enseñarla con datos inventados.
- **Comprobación de fuentes para la opción 10:** hice peticiones reales el 2026-12-07 (ver el anexo).
- **Preferencia:** la opción 10.
  - Los datos son reales, están vivos las 24 h y los he comprobado.
  - Para ver que funciona basta con abrir la web.
  - Va acumulando un histórico propio de puntualidad que no existe en ningún otro sitio.
  - La 5 tiene el mismo problema que la 1 (sin usuarios reales, la demo usa datos inventados) y además más riesgo técnico.
- **Decisión:** la opción 10, con el nombre **anden**. Empiezo solo con Renfe Cercanías, que cubre toda España, y más adelante añadiré otros operadores (EMT Málaga, dBus).

## D-007 · Stack
- **Fecha:** 2026-12-07 · **Estado:** Aceptada (la versión de Spring Boot la sustituye D-011)
- **Contexto:** quiero que el proyecto demuestre un nivel con el que encontrar trabajo en España. Ya conozco Java (DAM, PlayMatch).
- **Opciones:**
  - Backend: Java + Spring Boot, Kotlin + Spring Boot o Go.
  - Frontend: React, Angular o Vue.
- **Decisión:**
  - Backend: Java 21 + Spring Boot 3, con el Maven wrapper (no hace falta instalar Maven) y virtual threads.
  - Frontend: React 19 + TypeScript + Vite, con TanStack Query, MapLibre GL (react-map-gl), Tailwind y Recharts.
  - Tiempo real hacia el navegador: Server-Sent Events.
- **Por qué:**
  - Java con Spring es lo que más se pide en España, tanto en consultoras como en producto.
  - React tiene el mejor ecosistema de mapas.
  - SSE me basta para un flujo en un solo sentido, y el navegador reconecta solo.
  - Descarté Go porque sería un lenguaje nuevo para mí y se pide menos para perfiles junior.
  - Y Angular, porque tiene menos librerías para mapas.
- **Consecuencias:** las versiones exactas las saco de start.spring.io y de npm al crear cada proyecto, no de memoria.

## D-008 · PostgreSQL sin extensiones
- **Fecha:** 2026-12-07 · **Estado:** Aceptada
- **Contexto:** lo más probable es que lo despliegue en un plan gratuito (D-010), y no todos ofrecen TimescaleDB o PostGIS.
- **Opciones:** PostgreSQL con TimescaleDB y PostGIS, o PostgreSQL a secas.
- **Decisión:** PostgreSQL 17 sin extensiones, con las migraciones en Flyway. Para el histórico uso particionado nativo por día, y la geometría la resuelvo en la aplicación y en MapLibre.
- **Consecuencias:** funciona en cualquier PostgreSQL gestionado. PostGIS queda como mejora opcional («trenes cerca de mí»).

## D-009 · Ventana de horarios y agregados para una base de datos pequeña
- **Fecha:** 2026-12-07 · **Estado:** Aceptada
- **Contexto:** el GTFS de Renfe ocupa 300 MB descomprimido (1,8 millones de `stop_times`) porque cubre varias semanas con calendarios de un solo día, y las BD gratuitas rondan 1 GB.
- **Decisión:**
  - Importo solo los viajes de ayer, hoy y mañana (unos 150 000 `stop_times`).
  - El detalle de puntualidad (una fila por tren y parada) lo guardo 30 días en particiones diarias.
  - Cada noche lo agrego en `punctuality_daily` (línea × estación × hora × día), que guardo para siempre.
- **Consecuencias:**
  - no se pueden consultar horarios de más allá de mañana, pero tampoco es lo que busco;
  - el histórico agregado crece unos pocos MB al año;
  - borrar el detalle antiguo es un `DROP` de una partición, instantáneo.

## D-010 · Despliegue
- **Fecha:** 2026-12-07 · **Estado:** Propuesta (lo decido antes de la fase 5)
- **Contexto:** necesito un proceso siempre encendido que lea cada 30 s. Si uso un plan gratuito que se duerme cuando no hay tráfico, el histórico se queda con huecos.
- **Opciones gratuitas:**
  - Oracle Cloud Always Free: una VM ARM encendida 24/7. Pide tarjeta, recortó la cuota en 2026 y puede reclamar las VMs que no se usan.
  - Render free + Neon (1 GB) + Cloudflare Pages: Render se duerme a los 15 minutos y habría que mantenerlo despierto con un ping externo.
  - Mi PC o una Raspberry Pi con Cloudflare Tunnel: gratis, pero con huecos cuando esté apagado.
  - Google Cloud e2-micro: 1 GB de RAM.
  - Créditos de estudiante.
  - Como referencia de pago, un VPS de unos 4–5 €/mes.
- **Preferencia:** Oracle Always Free. Si no sale, Render + Neon + Cloudflare Pages.
- **Consecuencias para el diseño:** una sola imagen Docker configurable con variables de entorno, una JVM que funcione con 512 MB y una BD pequeña (D-009).

## D-011 · Spring Boot 4.2 en lugar de 3
- **Fecha:** 2026-12-07 · **Estado:** Aceptada · **Sustituye a:** la versión de Spring Boot de D-007
- **Contexto:** en D-007 puse «Spring Boot 3». Al generar el proyecto, start.spring.io me ofrecía la 4.2.0 por defecto, y como alternativas solo la 4.1.x y la 4.0.x. La rama 3.x ya no aparece.
- **Opciones:** Spring Boot 4.2.0, o fijar a mano una 3.5.x.
- **Decisión:** Spring Boot 4.2.0 (Spring Framework 7) con Java 21.
- **Por qué:** empezar un proyecto nuevo con una versión que el generador oficial ya no ofrece sería deuda técnica desde el primer día. Java 21 sigue siendo LTS y está soportado.
- **Consecuencias:**
  - los starters de test van por módulo (`spring-boot-starter-webmvc-test`, `-jdbc-test`…), como pide Boot 4;
  - las librerías que dependen de Spring, como springdoc, tienen que ser de su línea compatible con Boot 4.

## D-012 · Acceso a datos con Spring JDBC, sin JPA
- **Fecha:** 2026-12-07 · **Estado:** Aceptada
- **Contexto:** la carga diaria mete unos 150 000 `stop_times` de golpe, y el resto son lecturas con joins y agregados (salidas de una estación, puntualidad por franja). No hay un modelo de dominio rico que se edite.
- **Opciones:** Spring Data JPA (Hibernate), Spring Data JDBC, o Spring JDBC (`JdbcClient`) con SQL explícito.
- **Decisión:** Spring JDBC con `JdbcClient` y el SQL escrito a mano. La carga masiva la hago con `COPY`, a través del `CopyManager` del driver de PostgreSQL. El esquema lo lleva Flyway.
- **Por qué:**
  - `COPY` es mucho más rápido que los inserts por lotes de un ORM;
  - las consultas de puntualidad son SQL analítico (ventanas, `percentile_cont`), y para eso un ORM no me aporta nada;
  - sin caché de primer nivel ni carga perezosa, el consumo de memoria es predecible, y D-010 me limita a 512 MB.
- **Consecuencias:** tengo más SQL que mantener, pero lo cubro con tests de integración contra un PostgreSQL de verdad (Testcontainers). Si algún día hay entidades editables (usuarios, favoritos), me lo replantearé.

## D-013 · Importación GTFS: FastCSV, COPY y tablas de staging
- **Fecha:** 2026-12-07 · **Estado:** Aceptada
- **Contexto:** cada día leo un zip que ocupa 300 MB descomprimido (1,8 millones de `stop_times`) para quedarme con unas 110 000–180 000 filas. Mientras tanto la API tiene que seguir sirviendo los horarios.
- **Opciones:**
  - Para leer el CSV: un parser propio (`split`), Apache Commons CSV o FastCSV.
  - Para cargar: inserts por lotes (`JdbcClient`), `COPY` a tablas de staging y copia en una transacción, o renombrar tablas.
- **Decisión:**
  - FastCSV 4: no tiene dependencias, lee en streaming y entiende las comillas (con un `split`, una coma dentro de un nombre lo rompería todo).
  - Leo el zip con `ZipFile` (acceso aleatorio, sin descomprimir a disco) en este orden: `calendar` → `trips` → `stop_times`. Así filtro por la ventana sin depender del formato de los identificadores de Renfe.
  - Cargo con `COPY` en tablas `*_staging` (`UNLOGGED`). Después, en una sola transacción, hago `TRUNCATE` de las tablas vivas, `INSERT … SELECT` desde staging, calculo `stop_nucleo` y lo apunto en `feed_import`.
  - Guardo las horas GTFS tal cual (`*_secs`) y también resueltas a `timestamptz` con la regla de «mediodía menos 12 h», que cubre las horas de más de 24:00 y los cambios de hora.
- **Consecuencias:**
  - el GTFS real se importa en unos 2 s;
  - quien lea ve el horario anterior o el nuevo, nunca uno a medias (el `TRUNCATE` bloquea las lecturas durante el `INSERT`, menos de 1 s);
  - importar dos veces da el mismo resultado;
  - renombrar tablas sería más rápido, pero me obligaría a recrear índices y permisos, y con este tamaño no compensa.

## D-014 · Convenciones de la API REST
- **Fecha:** 2026-12-07 · **Estado:** Aceptada
- **Contexto:** la API la va a usar el frontend (fase 3) y cualquiera que la explore desde el portafolio, así que prefiero fijar las convenciones antes del primer endpoint.
- **Decisión:**
  - Rutas bajo `/api`, en inglés y en plural (`/api/routes`, `/api/stops`). La excepción es `nucleos`, un término de Renfe que no tiene buena traducción.
  - Las respuestas tienen su propia forma pública (records en `api`) y no exponen las filas de la BD. Traduzco los códigos GTFS a valores legibles (`route_type` 3 → `"mode": "bus"`, `wheelchair_boarding` → `accessible: true/false/null`) y pongo `#` a los colores.
  - Los errores van en formato Problem Details (RFC 9457): 400 si un parámetro está mal formado y 404 si el recurso no existe.
  - La documentación OpenAPI la genera springdoc 3 (la línea compatible con Boot 4, D-011) en `/api/docs`, con Swagger UI en `/api/docs/ui`. La descripción incluye la atribución a Renfe Data.
- **Consecuencias:** el contrato queda documentado sin tener que escribirlo a mano, y en la fase 3 podré generar los tipos del frontend desde `/api/docs`.

## D-015 · Lectura del tiempo real
- **Fecha:** 2026-12-07 · **Estado:** Aceptada
- **Contexto:** tengo que leer tres feeds GTFS-RT cada 30 s sin pasarme del `max-age` de Renfe. Si un feed se cae, no puede dejar sin datos a los otros ni a la web.
- **Opciones:**
  - Bindings: `com.google.transit:gtfs-realtime-bindings` (la última versión es de 2015), `org.mobilitydata:gtfs-realtime-bindings` (mantenido, protobuf 4) o generar las clases desde el `.proto`.
  - Programación: un `@Scheduled` cada 30 s para los tres feeds juntos, o un tic cada segundo que decide a qué feed le toca.
  - Simulación en los tests: el `HttpServer` del JDK (como en la fase 1) o WireMock.
- **Decisión:**
  - MobilityData 0.2.0. Es el sucesor oficial y me ahorra mantener un `.proto` y un plugin de compilación.
  - Cada feed lleva su propio calendario: lo leo cada 30 s (o cada `max-age`, si es mayor), con `If-None-Match`. Si falla, espera 1, 2, 4 y como mucho 5 minutos, y mientras tanto conserva sus últimos datos.
  - La instantánea (`RealtimeSnapshot`) es inmutable y la sustituyo entera con una `AtomicReference`. Así quien la lee (SSE, API) nunca ve un estado a medias y no necesito bloqueos.
  - Solo publico un evento (`RealtimeSnapshotUpdated`) cuando llegan datos nuevos, no con cada 304.
  - Los tipos de protobuf no salen del módulo `gtfs.realtime`; el resto del código usa records.
  - WireMock 3.13 (standalone) sirve los `.pb` reales que grabé. Uso la variante standalone porque lleva Jetty sombreado y no choca con el de Spring Boot 4.
- **Consecuencias:**
  - el estado de cada feed (`FeedStatus`: última lectura, fallos seguidos y último error) queda listo para el health del #5;
  - cuando no toca leer, el tic de 1 s solo cuesta comparar dos fechas;
  - los tests cubren 304, `max-age`, errores, timeouts y respuestas que no son GTFS-RT, sin salir a la red.

## D-016 · Estado en vivo por SSE
- **Fecha:** 2026-12-07 · **Estado:** Aceptada
- **Contexto:** el mapa (fase 3) necesita los trenes de un núcleo, o de toda España, actualizados cada 30 s. Ya elegí SSE en D-007; me falta decidir qué envío y cómo gestiono las conexiones.
- **Opciones:**
  - Contenido: el estado completo en cada evento, o solo los cambios (altas, bajas y movimientos).
  - Unión con los horarios: consultar la BD en cada petición, o una vez por instantánea y compartirla entre todos los clientes.
- **Decisión:**
  - El módulo `live` une cada instantánea nueva con los horarios en una sola consulta (unos 14 ms con 400 trenes reales) y guarda un `LiveState` inmutable. El módulo `api` solo filtra por núcleo y lo envía.
  - Cada evento `snapshot` lleva el estado completo del núcleo pedido: Madrid son unos 100 trenes y toda España, unos 80 KB cada 30 s. Así el cliente no tiene que reconstruir nada y una reconexión no pierde información. Dejo los cambios incrementales como mejora por si algún día el tamaño importa.
  - Al conectar envío el estado actual. Cada suscriptor recuerda el último que recibió, para no mandarle uno más antiguo si se cruza con una actualización.
  - Un comentario `ping` cada 15 s evita que los proxies corten la conexión y me sirve para detectar los clientes que se han ido. Las conexiones caducan a los 30 minutos y el navegador (`EventSource`) reconecta solo.
  - Cada envío va en su propio hilo virtual, para que un cliente lento no retrase a los demás.
  - Como destino uso el nombre de la última parada del viaje, porque Renfe deja vacío `trip_headsign` (solo lo traen 10 de 8 609 viajes).
  - `GET /api/live` devuelve lo mismo en JSON normal, para clientes sin SSE y para probar la API.
- **Consecuencias:**
  - la carga de la BD no depende de cuántos clientes haya;
  - si la consulta de horarios falla, sigo sirviendo el estado anterior;
  - un tren que no está en los horarios importados aparece igualmente, sin línea ni hora prevista, y su núcleo lo saco del `trip_id`.

## D-017 · Retrasos por parada y panel de salidas
- **Fecha:** 2026-12-07 · **Estado:** Aceptada
- **Contexto:** para el recorrido de un tren y el panel de una estación necesito la hora estimada en cada parada. Pero Renfe solo predice la próxima parada de cada tren (y da un retraso global del viaje), y no dice a qué hora salió de las anteriores.
- **Opciones:**
  - Mostrar el retraso solo en la próxima parada.
  - Aplicar ese retraso a todas las paradas siguientes.
  - Estimar cómo se recupera o se acumula el retraso con un modelo propio.
- **Decisión:**
  - Aplico el retraso de la próxima parada (o, si no lo hay, el del viaje) a esa parada y a las siguientes. Es lo que hacen los paneles de las propias estaciones y no me invento datos.
  - Las paradas por las que ya ha pasado las marco como `passed` y no les pongo retraso. El feed no dice cuándo salió el tren de ellas, y poner uno sería desnaturalizar la información, que es una de las condiciones de Renfe Data.
  - Para saber qué paradas ha pasado uso la posición del tren. Si no la tengo, la parada que predice el `TripUpdate`, y si tampoco, el reloj.
  - El panel de salidas busca desde 2 h antes hasta 3 h después y ordena por hora estimada. Quito los trenes cuya hora estimada ya pasó, así que un tren con retraso sigue en el panel hasta que sale. Los cancelados se ven hasta su hora prevista.
  - Un retraso `null` quiere decir «Renfe todavía no dice nada» (suele pasar con trenes que aún no han salido), que no es lo mismo que `0` («en hora»).
  - Reparto el #17 en dos PRs, viajes y salidas por un lado e incidencias por otro, para que cada uno se pueda revisar bien (D-002).
- **Consecuencias:**
  - la hora estimada de las paradas lejanas puede ser optimista o pesimista según el tren recupere o pierda tiempo, así que en la web la presentaré como estimación;
  - el histórico de puntualidad (fase 4) no usa estas estimaciones, sino los retrasos que observo cuando el tren pasa por cada parada.

## D-018 · Incidencias
- **Fecha:** 2026-12-09 · **Estado:** Aceptada
- **Contexto:** el panel de estación y el del tren (fase 3) tienen que mostrar los avisos de Renfe. En el feed real (ver `docs/DATA_SOURCES.md`) cada aviso va ligado a rutas o a paradas, nunca a las dos. Hay una ruta por sentido o ramal (`10T0017C5` y `10T0018C5` son la C5), algunos avisos llegan duplicados con el mismo id y rutas distintas, y unas pocas rutas no están en los horarios.
- **Opciones:**
  - Resolver nombres y colores en cada petición, o una vez por instantánea, como hago con el estado en vivo (D-016).
  - Para una estación: solo los avisos de esa parada, o también los de las líneas que paran en ella.
  - El texto: limpiarlo (quitar etiquetas como `#MadC5`, separar el euskera del castellano) o dejarlo tal cual.
- **Decisión:**
  - Creo un módulo `alerts` que, con cada instantánea nueva, junta los duplicados por id, agrupa las rutas en líneas (núcleo + nombre corto, con su color) y pone nombre y núcleos a las paradas. El resultado (`AlertBoard`) es inmutable y lo comparten todas las peticiones.
  - Si una ruta no está en los horarios, saco la línea de su id (`núcleo + T + 4 dígitos + nombre`, que cumplen las 281 rutas del GTFS), aunque sin color.
  - Los avisos que empiezan en el futuro o ya han terminado los descarto al leerlos y no al construir el tablero. Así no tengo que reconstruir nada cuando llega su hora.
  - `GET /api/alerts` admite los filtros `nucleo`, `stop` y `route`, combinables. Con `stop` incluyo también los avisos de las rutas que paran allí: una avería en la C5 importa en Atocha aunque Renfe no nombre Atocha.
  - Publico el texto tal como lo da Renfe, por la condición de no desnaturalizar. La causa y el efecto, si vienen, los paso a minúsculas (`modified_service`), igual que el resto de códigos de la API (D-014).
- **Consecuencias:**
  - en Rodalies, un aviso que nombra las 100 rutas sale en todas las estaciones, porque es lo que publica Renfe;
  - la web tendrá que mostrar bien textos con etiquetas y en dos idiomas;
  - el filtro por estación hace una consulta indexada (`stop_time` por `stop_id`) en cada petición.

## D-019 · Salud y métricas de los feeds
- **Fecha:** 2026-12-09 · **Estado:** Aceptada
- **Contexto:** Renfe no garantiza que los feeds estén siempre disponibles, y cuando uno falla el lector conserva los últimos datos (D-015). La API sigue respondiendo, pero con trenes que pueden estar desfasados. Quiero poder verlo desde fuera, tanto para el despliegue (fase 5) como para avisar en la web.
- **Opciones:**
  - Salud: `DOWN` cuando un feed falla, o un estado propio `DEGRADED` que siga respondiendo 200.
  - Cuándo considero que un feed está mal: por fallos seguidos o por la antigüedad de sus datos.
  - Métricas: solo `/actuator/metrics`, o añadir ya Prometheus.
- **Decisión:**
  - Añado un componente `realtime` a `/actuator/health` con el detalle de cada feed (antigüedad, última lectura, entidades, fallos seguidos y último error). Pasa a `DEGRADED` si los datos de algún feed tienen más de 5 minutos (`anden.realtime.stale-after`), contando desde la marca de tiempo que pone Renfe. Si un feed responde 304 sin parar, también acaba en `DEGRADED`, porque sus datos no se renuevan.
  - `DEGRADED` responde 200 y va entre `DOWN` y `UP`. Con `DOWN`, un balanceador sacaría de servicio una API que todavía es útil. Las sondas de liveness y readiness no lo tienen en cuenta.
  - Al arrancar dejo 5 minutos de margen hasta la primera lectura. Con el sondeo desactivado (en los tests), el componente sale `UNKNOWN` y no afecta al estado general.
  - Métricas con Micrometer: `anden.realtime.reads` (lecturas por feed y resultado: `modified`, `not_modified` o `error`), `anden.realtime.feed.age`, `.entities` y `.failures` por feed, y `anden.gtfs.import` (duración) y `anden.gtfs.import.failures` para los horarios.
  - De momento no añado Prometheus, porque no hay nada que lo lea. Lo pondré con el despliegue si me hace falta.
  - Los detalles de la salud son públicos (`show-details: always`): no tienen secretos y sirven para enseñar el estado de los datos.
- **Consecuencias:**
  - la web podrá avisar de que los datos están desfasados leyendo ese mismo estado;
  - un aviso de Renfe que no cambia no cuenta como desfasado, porque Renfe regenera los tres feeds cada pocos segundos aunque el contenido sea el mismo.

## D-020 · Token propio para release-please
- **Fecha:** 2026-12-09 · **Estado:** Aceptada
- **Contexto:** release-please (D-004) abría su PR con el `GITHUB_TOKEN` del workflow, y GitHub no lanza workflows por lo que hace ese token. El PR de la release se quedaba sin CI, y como la regla de `main` exige que pase, no lo podía integrar.
- **Opciones:**
  - Un token *fine-grained* propio para release-please.
  - Dejar que los administradores se salten la regla, lo que deja `main` sin protección para quien integra.
  - Cerrar y reabrir el PR a mano en cada release para que se lance el CI, que es fácil de olvidar.
- **Decisión:** creo el token *fine-grained* `anden-release-please`, limitado a este repositorio y con lectura y escritura en *Contents*, *Pull requests* e *Issues*. Lo guardo como el secreto `RELEASE_PLEASE_TOKEN`.
- **Consecuencias:**
  - el PR de la release pasa el mismo CI que el resto y lo integro igual;
  - el token caduca al año (diciembre de 2027) y tendré que renovarlo. Si se me pasa, el workflow de release fallará y lo veré en Actions.

## D-021 · Herramientas del frontend
- **Fecha:** 2026-12-09 · **Estado:** Aceptada
- **Contexto:** empiezo la fase 3. En D-007 ya elegí React 19, TypeScript, Vite, TanStack Query y Tailwind, pero me faltaba el resto: router, linter, formateador y cómo probar sin red. La plantilla oficial de Vite (`create-vite` 9.4) ya viene con TypeScript 7 y con oxlint en lugar de ESLint.
- **Opciones:**
  - Linter: ESLint con typescript-eslint, u oxlint. typescript-eslint 8.75 solo admite hasta TypeScript 6.0, así que para usar ESLint tendría que bajar a TypeScript 6.
  - Router: React Router (modo librería) o TanStack Router.
  - Tests: Vitest con MSW, o simulando `fetch` a mano.
- **Decisión:**
  - TypeScript 7 en modo estricto (con `noUncheckedIndexedAccess`) y oxlint con los avisos tratados como errores. Si typescript-eslint llega a TypeScript 7 y oxlint se me queda corto, me lo replantearé.
  - Prettier, con el plugin de Tailwind para ordenar las clases.
  - React Router en modo librería (`createBrowserRouter`). Es el más conocido y la app tiene pocas rutas. No uso SSR, porque la API ya da los datos y la web es una SPA.
  - Tailwind 4 con su plugin de Vite, sin fichero de configuración.
  - Vitest con Testing Library y MSW. Los tests montan la app entera con un router en memoria y MSW responde a `/api`. Si una petición no tiene handler, el test falla, igual que en el backend nada sale a la red.
  - En desarrollo, Vite redirige `/api` y `/actuator` al backend (`:8080`). El navegador ve un solo origen, como en producción, y no necesito CORS.
  - De momento escribo los tipos de la API a mano. Los generaré desde `/api/docs` (D-014) cuando use más endpoints.
- **Consecuencias:**
  - el CI tiene un job `Frontend` (formato, lint, tipos, build y tests con cobertura) que he hecho obligatorio en `main`;
  - oxlint no tiene todas las reglas de ESLint, pero sí las de React y hooks, que son las que me importan aquí.

## D-022 · Mapa en vivo
- **Fecha:** 2026-12-09 · **Estado:** Aceptada
- **Contexto:** el #7 pide un mapa con los trenes de un núcleo coloreados según el retraso, el trazado de las líneas y un panel con la información del tren. En D-007 elegí MapLibre GL (react-map-gl). Me faltaban unas teselas gratuitas y un criterio para los colores. Para los trazados tendría que importar `shapes.txt`, que hasta ahora no importaba (D-013).
- **Opciones:**
  - Teselas: OpenFreeMap (sin clave ni límites), MapTiler (con clave y cuota gratuita), CARTO (en su plan gratuito solo permite uso no comercial) o servirlas yo mismo.
  - Trenes en el mapa: un `Marker` de React por tren, o una capa `circle` de MapLibre con GeoJSON.
  - Datos: pedir `/api/live` cada 30 s, o usar el flujo SSE (D-016).
- **Decisión:**
  - OpenFreeMap con el estilo `positron`, claro y apagado para que destaquen los trenes. Sus condiciones están en `docs/DATA_SOURCES.md`. El estilo pone los nombres en inglés (`name_en`), así que la web lo descarga y los cambia por `name:es`, que también traen las teselas. Si no consigue leerlo, usa el original.
  - Una capa `circle`. Rodalies tiene 130 trenes, y cientos de marcadores DOM se notan al mover el mapa, mientras que una capa de MapLibre se pinta con WebGL. El relleno indica el retraso y el borde, el color de la línea.
  - Colores del retraso: en hora (menos de 1 minuto, adelantos incluidos), de 1 a 5 minutos, más de 5, sin datos (`delay` nulo) y cancelado. «Sin datos» no es lo mismo que «en hora» (D-017).
  - SSE con `EventSource`. Al cambiar de núcleo cierro el flujo y abro otro. Mientras el navegador reconecta mantengo los últimos datos, y la cabecera dice de qué hora son.
  - El núcleo y el tren seleccionado van en la URL (`?nucleo=51&tren=…`), así que se pueden compartir y el botón «atrás» funciona. Por defecto abro Madrid.
  - Encuadro el mapa con las estaciones del núcleo (`/api/stops`), sin coordenadas escritas a mano.
  - MapLibre se carga aparte (`lazy`), porque ocupa 1,1 MB de los 1,5 MB del build. Le indico dónde está su *worker* con la prop `workerUrl`, porque lo busca junto a su propio módulo y Vite lo sirve desde otro sitio.
  - Reparto el #7 en dos PRs, como hice con el #17 (D-017): primero el mapa, los trenes y el panel, y después los trazados, que necesitan cambios en el backend.
- **Consecuencias:**
  - como jsdom no tiene WebGL, en los tests sustituyo el mapa por una lista de trenes. El mapa de verdad lo probarán los E2E (#9);
  - si OpenFreeMap deja de funcionar, la web sigue mostrando los trenes sin mapa de fondo y me basta con cambiar la URL del estilo. Su instancia pública no tiene SLA.

## D-023 · Trazado de las líneas
- **Fecha:** 2026-12-09 · **Estado:** Aceptada
- **Contexto:** es la segunda parte del #7 (D-022). El GTFS trae `shapes.txt` (144 trazados y 123 734 puntos, 4,2 MB), que hasta ahora no importaba. Lo que vi en el feed real está en `docs/DATA_SOURCES.md`. Lo que más me importa: cada ruta usa un solo trazado, cada trazado es de una sola línea, y los 72 `X_INV` son exactamente el mismo recorrido que `X` en sentido contrario.
- **Opciones:**
  - Guardar todos los puntos y simplificarlos en cada petición, o simplificarlos al importar.
  - Dibujar los dos sentidos, o uno por línea.
  - Formato: un JSON propio o GeoJSON.
- **Decisión:**
  - Importo solo los trazados de los viajes de la ventana (D-009), simplificados con Douglas-Peucker a 10 m. En el mapa de un núcleo, 10 m quedan por debajo de un píxel. Con los datos reales me quedan 133 trazados y 22 393 puntos (un 82 % menos), 2,4 MB en la BD. Van en la misma carga y en la misma transacción que el resto de horarios (D-013).
  - La simplificación la hago en Java (`Polyline`), con una proyección equirectangular, porque la BD no tiene PostGIS (D-008).
  - `GET /api/shapes?nucleo=` devuelve GeoJSON (`FeatureCollection` de `LineString`), que MapLibre dibuja tal cual. Cada línea lleva su nombre y su color.
  - Si se usan `X` y `X_INV`, me quedo solo con `X`, y así dibujo un sentido por línea.
  - En el mapa, las líneas van debajo de los trenes, semitransparentes y con el color de cada una.
- **Consecuencias:**
  - el trazado de Madrid ocupa 44 KB (12 KB con gzip) y el de Rodalies, 97 KB;
  - 68 viajes de la ventana no tienen trazado (son de 2 líneas). Esas líneas no se dibujan, pero sus trenes sí aparecen;
  - si Renfe cambiara la forma de nombrar los `_INV`, se dibujarían los dos sentidos uno encima del otro, y ya está.

---

## Anexo A · Disponibilidad de datos abiertos de transporte (lo comprobé el 2026-12-07)

Todas las peticiones las hice con un User-Agent identificable y sin claves. El «tamaño» es lo que descargué en ese momento.

| Fuente | Endpoint | Resultado | Notas |
|---|---|---|---|
| Renfe Cercanías — posiciones (GTFS-RT) | `https://gtfsrt.renfe.com/vehicle_positions.pb` (y `.json`) | 200, ~35 KB pb / ~157 KB json | 407 trenes en toda España; datos de hace 6 s; `Cache-Control: max-age=30`. Incluye los núcleos de Murcia/Alicante |
| Renfe Cercanías — retrasos (GTFS-RT) | `https://gtfsrt.renfe.com/trip_updates.pb` | 200, ~29 KB | Lo necesito para calcular la puntualidad |
| Renfe Cercanías — avisos (GTFS-RT) | `https://gtfsrt.renfe.com/alerts.pb` | 200, ~31 KB | Incidencias |
| Renfe Cercanías — horarios (GTFS) | `https://ssl.renfe.com/ftransit/Fichero_CER_FOMENTO/fomento_transit.zip` | 200, zip | Hay quejas de que faltan trenes de Rodalies (RG1, RT2) |
| EMT Málaga — posiciones (GTFS-RT) | `https://gtfs.emtmalaga.es/GTFSRTapi/api/vehicleposition` | 200, ~12 KB | Sin token |
| EMT Málaga — retrasos (GTFS-RT) | `https://gtfs.emtmalaga.es/GTFSRTapi/api/tripupdate` | 200, ~34 KB | Sin token |
| EMT Málaga — horarios (GTFS) | `https://gtfs.emtmalaga.es/GTFS/google_transit.zip` | 200, 6,7 MB | |
| Málaga — posiciones (CSV municipal) | `datosabiertos.malaga.eu/…/lineasyubicaciones.csv` | 200, se actualiza cada minuto | CC BY 4.0. Una alternativa sencilla |
| dBus Donostia — posiciones (GTFS-RT) | `opendata.euskadi.eus/transport/moveuskadi/dbus/gtfsrt_dbus_vehicle_positions.pb` | 200 (redirige a S3), ~8 KB | El robots.txt no lo prohíbe |
| Bilbobus — posiciones | misma ruta con `bilbobus` | 200 pero 0 bytes | Vacío en ese momento, no me fío |
| Bizkaibus — posiciones | misma ruta con `bizkaibus` | 403 | No disponible |
| Murcia ciudad (bus y tranvía) | NAP (`nap.transportes.gob.es`) | Solo horarios (GTFS estático), con registro | Sin tiempo real público |

Lo que me quedaba pendiente antes de implementar:
- leer y apuntar la licencia y las condiciones de uso de Renfe Data y de EMT Málaga (los catálogos indican CC BY 4.0, así que hay que citar la fuente);
- el `robots.txt` de `gtfsrt.renfe.com` devuelve una página de «Request Rejected» de su cortafuegos y no un robots.txt de verdad.

Ritmo de consulta: una vez cada 30 s como mucho, que es lo que indica la propia caché de Renfe.

Fuentes que consulté: data.renfe.com (dataset «Ubicación de los vehículos», GTFS-RT), mobilitydatabase.org, transit.land, datosabiertos.malaga.eu, opendata.euskadi.eus y pysae.com (un artículo sobre GTFS-RT en España).
