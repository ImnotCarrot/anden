# Registro de decisiones — anden

Aquí apunto cada decisión técnica con su fecha, el contexto, las opciones que barajé, lo que elegí y lo que implica. No borro ninguna: si cambio de idea, añado otra entrada que la sustituye y marco la antigua como «Sustituida por D-xxx». Las antiguas D-002 a D-005 (ramas, commits, versiones y repositorio) las junté en D-001 el 2026-12-09, y por eso la numeración salta.

Estados: **Propuesta** (aún sin confirmar) · **Aceptada** · **Sustituida**.

---

## D-001 · Flujo de trabajo
- **Fecha:** 2026-12-07 · **Estado:** Aceptada
- **Ramas:** GitHub Flow. Ramas cortas `tipo/descripcion` que entran en `main` por PR, con el CI en verde, enlazando su issue (`Closes #n`). Integro con «Rebase and merge» para que `main` quede lineal. `main` está protegida: PR obligatorio, CI en verde, historial lineal y sin force-push. Git Flow (`develop`, `release/*`) sobra para un proyecto de este tamaño.
- **Commits:** Conventional Commits en inglés (`tipo(ámbito): resumen`, 72 caracteres como mucho), un cambio lógico por commit y que compile por sí solo. Lo comprueba un hook `commit-msg` (commitlint con lefthook, que funciona igual en Windows sin scripts de shell) y otra vez el CI.
- **Versiones:** SemVer, en `0.x` hasta el despliegue. release-please genera el `CHANGELOG.md` a partir de los commits y crea la etiqueta y la release al integrar su PR.
- **Repositorio:** licencia MIT, `.gitattributes` con `eol=lf` (desarrollo en Windows y despliego en Linux), Dependabot para las dependencias y gitleaks en el CI.

## D-006 · Alcance: Cercanías de Renfe
- **Fecha:** 2026-12-07 · **Estado:** Aceptada
- **Contexto:** quería un proyecto con datos reales que cambien solos, y no uno que solo funcione con datos de ejemplo. Antes de decidirme hice peticiones reales a varias fuentes de transporte en España (ver `docs/DATA_SOURCES.md`).
- **Decisión:** Cercanías de Renfe en tiempo real, con el nombre **anden**.
  - Los feeds GTFS-RT son abiertos, sin clave, cubren toda España y están vivos las 24 h.
  - Cruzando posiciones y retrasos con los horarios puedo ir guardando un histórico de puntualidad, que Renfe no publica.
- **Consecuencias:** empiezo solo con Renfe. EMT Málaga y dBus también tienen GTFS-RT abierto y quedan como candidatas para más adelante.

## D-007 · Stack
- **Fecha:** 2026-12-07 · **Estado:** Aceptada (la versión de Spring Boot la sustituye D-011)
- **Opciones:**
  - Backend: Java + Spring Boot, Kotlin + Spring Boot o Go.
  - Frontend: React, Angular o Vue.
- **Decisión:**
  - Backend: Java 21 + Spring Boot 3, con el Maven wrapper (no hace falta instalar Maven) y virtual threads.
  - Frontend: React 19 + TypeScript + Vite, con TanStack Query, MapLibre GL (react-map-gl), Tailwind y Recharts.
  - Tiempo real hacia el navegador: Server-Sent Events.
- **Por qué:**
  - Spring Boot me da de serie lo que necesito (planificación de tareas, JDBC, Actuator, OpenAPI), y los virtual threads simplifican tener muchas conexiones SSE abiertas.
  - React tiene el mejor ecosistema de mapas; Angular y Vue tienen menos librerías para MapLibre.
  - SSE me basta para un flujo en un solo sentido, y el navegador reconecta solo.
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
- **Fecha:** 2026-12-07 · **Estado:** Sustituida por D-030
- **Contexto:** necesito un proceso siempre encendido que lea cada 30 s. Si uso un plan gratuito que se duerme cuando no hay tráfico, el histórico se queda con huecos.
- **Opciones gratuitas:**
  - Oracle Cloud Always Free: una VM ARM encendida 24/7. Pide tarjeta, recortó la cuota en 2026 y puede reclamar las VMs que no se usan.
  - Render free + Neon (1 GB) + Cloudflare Pages: Render se duerme a los 15 minutos y habría que mantenerlo despierto con un ping externo.
  - Mi PC o una Raspberry Pi con Cloudflare Tunnel: gratis, pero con huecos cuando esté apagado.
  - Google Cloud e2-micro: 1 GB de RAM.
  - AWS Amplify, descartada (la miré el 2026-12-09). Su plan Basic cuesta 0 $ al mes, pero va sobre una cuenta de AWS, y sin tarjeta esa cuenta solo es gratis 6 meses. Pasado ese tiempo la suspenden y, si no pasas a un plan de pago, la acaban borrando. Aunque fuera gratis para siempre tampoco me vale: aloja frontends y un backend serverless que se duerme a los 5 minutos sin tráfico, no una JVM encendida todo el día. Y para el frontend ya tengo Cloudflare Pages.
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
- **Contexto:** la API la va a usar el frontend (fase 3) y cualquiera que quiera consumirla, así que prefiero fijar las convenciones antes del primer endpoint.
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
  - Los detalles de la salud son públicos (`show-details: always`): no tienen secretos y la web los necesita para avisar de que los datos están desfasados.
- **Consecuencias:**
  - la web podrá avisar de que los datos están desfasados leyendo ese mismo estado;
  - un aviso de Renfe que no cambia no cuenta como desfasado, porque Renfe regenera los tres feeds cada pocos segundos aunque el contenido sea el mismo.

## D-020 · Token propio para release-please
- **Fecha:** 2026-12-09 · **Estado:** Aceptada
- **Contexto:** release-please (D-001) abría su PR con el `GITHUB_TOKEN` del workflow, y GitHub no lanza workflows por lo que hace ese token. El PR de la release se quedaba sin CI, y como la regla de `main` exige que pase, no lo podía integrar.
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
- **Fecha:** 2026-12-09 · **Estado:** Aceptada (cómo se pintan los trenes lo sustituye D-032)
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
  - si Renfe cambiara la forma de nombrar los `_INV`, se dibujarían los dos sentidos uno encima del otro, sin más efecto.

## D-024 · Panel de estación e incidencias
- **Fecha:** 2026-12-09 · **Estado:** Aceptada
- **Contexto:** el #8 pide una pantalla de salidas como la de los andenes, con el retraso en directo, y una página de incidencias, que se vean bien en el móvil y sean accesibles. La API ya lo da todo (`/api/stops/{id}/departures` y `/api/alerts`, D-017 y D-018), así que es solo frontend.
- **Opciones:**
  - Para refrescar el panel: pedirlo cada 30 s, o un flujo SSE por estación.
  - Para buscar estaciones: un endpoint de búsqueda nuevo, o filtrar en el navegador la lista del núcleo (`/api/stops`).
  - Para el panel: una tabla o una lista de tarjetas.
- **Decisión:**
  - El panel lo pido cada 30 s con TanStack Query (`refetchInterval`), que es lo mismo que tarda el backend en leer Renfe. Un flujo SSE por estación me obligaría a montar en el backend otra suscripción por parada, y para una pantalla que se mira un rato no compensa. Los avisos los pido cada minuto.
  - La búsqueda la hago en el navegador sobre las estaciones del núcleo, sin distinguir mayúsculas ni acentos («cercanias» encuentra «Cercanías»). Madrid tiene unas 95 y Rodalies unas 200, así que no merece un endpoint.
  - El panel es una `<table>` con su `caption`, porque es tabla de verdad (hora, línea, destino, estado) y así un lector de pantalla puede ir por columnas. Es oscuro, como los de las estaciones. Cuando el retraso o el adelanto llega al minuto, enseño la hora estimada y debajo la prevista tachada. El estado siempre va en texto («3 min tarde», «Sin datos», «Cancelado») y no solo con el color.
  - Debajo del panel aviso de que las horas estimadas son orientativas, porque Renfe solo da el retraso hasta la próxima parada y yo lo aplico al resto del recorrido (D-017).
  - Los avisos se ven tal cual los publica Renfe, con sus etiquetas, sus saltos de línea y el euskera (D-018). Si nombran estaciones, enlazan a su panel. En la página de una estación salen encima de las salidas, también los de las líneas que paran allí.
  - Rutas: `/estaciones?nucleo=`, `/estaciones/:id` e `/incidencias?nucleo=`. El núcleo va en la URL, como en el mapa (D-022), y desde el panel de un tren en el mapa se puede ir a la estación donde está.
- **Consecuencias:**
  - cada pantalla de estación abierta hace una petición cada 30 s; con los horarios en memoria y una consulta indexada (D-017), el backend lo aguanta de sobra;
  - en el móvil la tabla tiene cuatro columnas y los destinos largos se parten en dos líneas, pero cabe sin scroll horizontal.

## D-025 · Pruebas E2E con Playwright
- **Fecha:** 2026-12-10 · **Estado:** Aceptada (cómo se sirve la web lo sustituye D-031)
- **Contexto:** el #9 pide levantar el backend con docker compose, leyendo de WireMock, y pasar Playwright en el CI. El mapa necesita WebGL y jsdom no lo tiene, así que hasta ahora `TrainMap` no tenía tests (D-022). El problema está en las fechas: una grabación del tiempo real solo casa con los horarios del día en que se hizo (los `trip_id` llevan el `service_id`, que vale para una sola fecha), y el backend importa la ventana de ayer, hoy y mañana según su reloj.
- **Opciones:**
  - Para las fechas: reescribir el calendario del GTFS para que valga todos los días, generar feeds sintéticos con la fecha del momento, o arrancar el reloj del backend en la hora de la grabación.
  - Para servir la web: `vite preview` desde Playwright, con el mismo proxy que en desarrollo, o un contenedor con nginx.
  - Navegadores: los tres de Playwright, o solo Chromium en escritorio y en móvil.
- **Decisión:**
  - Grabo una lectura real de los tres feeds y recorto el GTFS de ese día con `e2e/scripts/build-gtfs-fixture.mjs`, que copia las filas tal cual. WireMock los sirve en el entorno `infra/docker-compose.e2e.yml`, con las mismas cabeceras que Renfe.
  - Añado `anden.start-time`: si se indica, el reloj del backend empieza en esa hora y avanza normal desde ahí. En el entorno E2E arranca justo después de la grabación, así que la ventana, los retrasos y las salidas son los de aquel momento. Reescribir el calendario dejaría las horas de paso desfasadas respecto al reloj, y unos feeds sintéticos ya no serían datos reales. Sin la propiedad, el reloj es el del sistema, como hasta ahora.
  - El backend corre con su imagen Docker (`backend/Dockerfile`), la misma que usaré para desplegar (D-010). Así el E2E prueba también la imagen.
  - La web la sirve `vite preview` con el build de producción. Cómo se servirá en producción lo decido con el despliegue, y no quiero adelantarlo aquí.
  - Solo Chromium, en escritorio y en un móvil (Pixel 7). Lo que pruebo es la integración con el backend y el mapa, no diferencias entre motores.
  - Nada sale a la red, igual que en el resto de tests: el estilo de OpenFreeMap se sustituye por un fondo vacío y cualquier otra petición externa se corta.
  - Antes de empezar, Playwright espera a que el backend haya importado los horarios y los trenes ya tengan línea.
- **Consecuencias:**
  - el job `E2E` del CI construye la imagen, levanta el entorno y pasa los tests en escritorio y en móvil;
  - el GTFS recortado ocupa 1,6 MB (un día completo, 4 978 viajes). Si cambio el formato de los datos, tengo que volver a grabar los feeds y regenerarlo con el script;
  - los tests pueden comprobar datos concretos de la grabación (94 trenes en Madrid, el retraso de un tren), pero las salidas dependen del reloj, que sigue avanzando, así que en el panel solo compruebo que hay salidas.

## D-026 · Cómo leo los estados de los trenes de Renfe
- **Fecha:** 2026-12-10 · **Estado:** Aceptada
- **Contexto:** para registrar la puntualidad (#10) necesito saber cuándo sale un tren de cada parada. Grabé 10 minutos del feed (ver `docs/DATA_SOURCES.md`) y vi que Renfe usa `IN_TRANSIT_TO X` cuando el tren acaba de salir de X, y no cuando va hacia X, que es lo que dice la especificación de GTFS-RT. anden lo leía según la especificación, así que el panel del tren decía «De camino a» la parada de la que acababa de salir, y el recorrido del viaje no la marcaba como pasada (#42).
- **Opciones:** seguir la especificación, o leer el feed como lo usa Renfe.
- **Decisión:**
  - Leo el feed como lo usa Renfe. Al leerlo traduzco `IN_TRANSIT_TO` a un estado propio, `DEPARTED_FROM`, para que el resto del código no tenga que saber de esta rareza. Sigue siendo lo que publica Renfe, solo con el nombre que le corresponde.
  - En la API, el estado pasa de `in_transit` a `departed`, y en la web, de «De camino a» a «Ha salido de». No mantengo el valor antiguo porque estamos en 0.x y el único cliente es la web.
  - Una vez que el tren ha salido de una parada, la doy por pasada en el recorrido y su hora prevista pasa a ser la de salida.
  - Si una posición llega sin estado, la trato como `INCOMING_AT`: no doy por pasada una parada sin pruebas.
- **Consecuencias:**
  - el registro de puntualidad puede usar el momento en que el tren sale de cada parada;
  - si Renfe empieza a seguir la especificación, lo notaré en los datos (veré `IN_TRANSIT_TO` antes de `STOPPED_AT` en la misma parada) y bastará con cambiar la traducción en `FeedMapper`.

## D-027 · Observaciones de puntualidad
- **Fecha:** 2026-12-10 · **Estado:** Aceptada
- **Contexto:** el #10 pide guardar el retraso de cada tren en cada parada, en una tabla particionada por día y con un upsert para que repetir no duplique. En los 10 minutos que grabé (ver `docs/DATA_SOURCES.md`) vi cuatro cosas que importan aquí:
  - el feed no dice a qué hora sale un tren de una parada, solo su estado en cada lectura (llegando, parado o ha salido, D-026);
  - el retraso es siempre el del viaje, en minutos enteros;
  - el retraso crece mientras el tren está parado;
  - en el 89 % de las paradas intermedias veo el tren parado al menos una vez.
- **Opciones:**
  - Detectar el paso con un estado en memoria por tren (en qué parada estaba antes), o guardar en cada lectura lo que se ve y dejar que la base de datos se quede con lo mejor.
  - Qué retraso guardar: el primero que veo en la parada, el último, o el de la salida.
  - De dónde sacar el horario: una consulta propia, o el `LiveState`, que ya lo une con cada tren una vez por instantánea (D-016).
- **Decisión:**
  - Con cada `LiveState` guardo una observación por tren en la parada a la que se refiere su posición: el retraso que da Renfe, la hora prevista y qué prueba tengo de que estaba allí («llegando», «parado» o «ha salido»).
  - Hago un upsert por fecha de servicio, viaje y secuencia de la parada, que solo cambia la fila si la prueba nueva es mejor: «ha salido» > «parado» > «llegando». Con la misma prueba se queda la primera. Así:
    - el retraso de salida es el del momento en que veo salir el tren, y no crece mientras va hacia la siguiente parada;
    - un tren parado al final del recorrido o que no se mueve no infla su retraso;
    - un salto del GPS hacia atrás no deshace una salida;
    - repetir una lectura no cambia nada.
  - No guardo nada sin estado en memoria, así que un reinicio no pierde ni duplica datos.
  - No me invento las paradas que no veo (un tren que se salta dos entre lecturas). Tampoco guardo los trenes cancelados, los que no tienen retraso ni los que no están en el horario.
  - El módulo `punctuality` escucha `LiveStateUpdated`. A cada tren le añado la fecha de servicio y la secuencia de su parada, que ya venían en la misma consulta. Guardo la línea, el núcleo y la ruta en cada fila, porque los horarios solo duran tres días (D-009) y el detalle dura 30.
  - Una partición por fecha de servicio, que la aplicación crea antes de escribir en ella. Las antiguas las borrará la agregación nocturna (#11).
  - Métricas: `anden.punctuality.observations` (filas nuevas o mejoradas) y `anden.punctuality.failures`.
- **Consecuencias:**
  - en una prueba de 5 minutos con datos reales, con el sondeo cada 30 s, guardé 622 observaciones de 391 trenes (236 de salida, 240 de parado y 146 de llegada);
  - cada fila ocupa unos 180 B contando el índice. Con 67 000 paradas al día como mucho, son unos 12 MB diarios y 360 MB para los 30 días de detalle. Cabe en una BD de 1 GB, pero es lo que más ocupa: si hace falta, puedo guardar menos días;
  - las observaciones de «llegando» y «parado» miden más bien el retraso de llegada. La agregación tendrá que decidir si las mezcla con las de salida o las separa.

## D-028 · Agregación diaria de la puntualidad
- **Fecha:** 2026-12-10 · **Estado:** Aceptada
- **Contexto:** el #11 pide agregar cada noche por línea, estación, hora y día en `punctuality_daily`, borrar las particiones antiguas y que repetirlo no duplique nada. En D-027 dejé pendiente qué observaciones cuentan: las de «llegando» y «parado» miden más bien el retraso de llegada, y las de «ha salido», el de salida.
- **Opciones:**
  - Qué agregar: solo las salidas, o las tres pruebas mezcladas.
  - Qué guardar por grupo: percentiles, o contadores que se puedan sumar entre días.
  - Cuándo agregar: solo el día anterior, o todos los días pendientes.
- **Decisión:**
  - Solo cuento las salidas («ha salido», D-027), que son las más fiables. Para cada línea, estación y hora de la salida prevista guardo también cuántas salidas había en el horario. Así se ve la cobertura (cuántas vi de las que había) en lugar de esconder las que no vi.
  - Las salidas previstas las saco de `stop_time` del día, sin contar la última parada de cada viaje, que es una llegada. Cuento también las rutas de autobús (`route_type` 3): pensaba dejarlas fuera, pero algunos de sus viajes sí envían posiciones (8 en la grabación del día 10, entre ellos la C9 de Madrid). Si el horario de ese día ya no está cargado (D-009), dejo `scheduled` a `null` en lugar de poner un 0 que no es cierto.
  - Por grupo guardo contadores que se pueden sumar entre días, horas o estaciones: salidas vistas, en hora (menos de 1 minuto, adelantos incluidos), de 1 a 5 minutos y de más de 5 (los mismos umbrales que los colores del mapa, D-022), y la suma y el máximo del retraso. Los percentiles no se pueden sumar, y para la web (#18) basta con la media y el reparto por tramos.
  - Cada día se agrega en una transacción: borro sus filas e inserto las nuevas. Lo apunto en `punctuality_day` con sus totales, así que repetirlo da el mismo resultado.
  - El job corre a las 04:30 (`anden.punctuality.cron`), cuando ya han terminado los trenes que pasan de medianoche. También corre al arrancar. Agrega todos los días anteriores a hoy que no estén agregados, así que recupera las noches en las que el servidor estuvo apagado.
  - Después borra las particiones de más de 30 días (`anden.punctuality.retention-days`). Si alguna no estaba agregada, la agrega antes de borrarla. Si algo falla, no borra nada.
- **Consecuencias:**
  - con datos reales, el día 10 tenía 62 210 salidas previstas. En los 5 minutos que grabé vi 261, todas de la hora de las 11 de Madrid;
  - el histórico agregado crece unas 18 000 filas al día (las del día 10), una por línea, estación y hora con servicio. Es más de lo que calculé en D-009, porque también guardo las horas sin observaciones (para la cobertura). Si llega a pesar demasiado, puedo dejar de guardar las filas con `observed = 0` y calcular la cobertura en `punctuality_day`.

## D-029 · API y página de puntualidad
- **Fecha:** 2026-12-10 · **Estado:** Aceptada
- **Contexto:** el #18 pide un ranking de líneas y estaciones, un mapa de calor por hora y día y la evolución día a día con Recharts. Los datos ya están en `punctuality_daily` (D-028). Me faltaba decidir qué da la API, cómo ordeno los rankings y cómo dibujo cada cosa.
- **Opciones:**
  - API: un endpoint por gráfico, o uno que lo dé todo para un núcleo y un rango de días.
  - Mapa de calor: hora × fecha, u hora × día de la semana.
  - Rankings: por porcentaje en hora, por retraso medio, o por porcentaje de más de 5 minutos.
  - Gráficos: todo con Recharts, o Recharts solo para la evolución.
- **Decisión:**
  - `GET /api/punctuality?nucleo=&days=` (o `from` y `to`) lo da todo de una vez: el resumen, las líneas, las estaciones, el día de la semana y la hora, y cada día. Son cinco consultas agrupadas sobre `punctuality_daily`. La página las necesita todas a la vez, y así hace una sola petición. Por defecto son los últimos 30 días hasta ayer, y como mucho 366.
  - El periodo se pide en días (`days=7`) y es el servidor quien decide qué día fue ayer. La primera versión calculaba las fechas en el navegador, y con el reloj del backend desplazado (D-025) pedía un rango donde no había datos.
  - Cada grupo lleva contadores (vistas, previstas, en hora, de 1 a 5 min, de más de 5 min), el retraso medio y el máximo. Los nombres de las estaciones y los colores de las líneas salen de los horarios cargados: si una línea o una estación ya no está, sale sin color o con su id.
  - La API no ordena los rankings. Los ordeno en la web por porcentaje de salidas en hora, después por retraso medio y después por salidas vistas. Dejo fuera las líneas y estaciones con menos de 20 salidas vistas, porque con tan pocas el porcentaje no significa nada, y digo cuántas he dejado fuera.
  - El mapa de calor es día de la semana × hora de la salida prevista. Con hora × fecha, 90 días serían 90 filas, y lo que interesa es si las horas punta de los lunes van peor. Las horas de después de medianoche van al final, porque pertenecen al día de servicio anterior. Es una tabla HTML con el porcentaje escrito en cada celda y cinco tonos de un mismo verde, sin Recharts: Recharts no tiene mapa de calor, y una tabla se puede leer con un lector de pantalla.
  - La evolución diaria es un gráfico de barras apiladas de Recharts 3.11 con el reparto de cada día. Uso los mismos colores que en el mapa (D-022). Con el validador de paletas, verde y ámbar quedan justos para el daltonismo (ΔE 7), así que el gráfico lleva siempre su leyenda en texto, el orden de apilado fijo y una tabla con los mismos datos.
  - Recharts va en su propio trozo y solo se descarga al abrir la página: son 122 KB con gzip.
  - Al final de la página explico cómo calculo la puntualidad y que es elaboración propia, como piden las condiciones de Renfe Data (ver `docs/DATA_SOURCES.md`).
- **Consecuencias:**
  - en los E2E no hay días anteriores a la grabación, así que solo compruebo el mensaje de que aún no hay datos. Los gráficos con datos los prueban los tests de la web, con datos de ejemplo;
  - con los 5 minutos que grabé el día 10, Madrid sale con un 4 % de salidas en hora y una media de 10 min 46 s de retraso. Son 93 salidas de 17 277 previstas, así que no dicen nada todavía. Para ver algo con sentido hacen falta días enteros con el backend leyendo sin parar.

## D-030 · Despliegue en mi PC con Tailscale Funnel
- **Fecha:** 2026-12-10 · **Estado:** Aceptada · **Sustituye a:** D-010
- **Contexto:** en D-010 dejé el hosting sin decidir. Antes de elegir volví a mirar las opciones, porque desde entonces han cambiado varias cosas. También medí lo que va a ocupar la base de datos: cada fila de `punctuality_daily` ocupa unos 149 B con su índice, y con unas 18 000 filas al día (D-028) son 2,7 MB diarios, cerca de 1 GB al año. A eso se suman unos 360 MB de detalle (D-027).
- **Opciones (comprobadas el 2026-12-10):**
  - Render free + Neon free, que era la alternativa de D-010, ya no me sirve por dos motivos:
    - el servicio gratuito de Render se duerme a los 15 minutos sin visitas, y mientras duerme no lee Renfe;
    - Neon free da 1 GB por proyecto y 100 horas de cómputo de 0,25 CU al mes (unas 400 h). Con una escritura cada 30 s la base de datos no se suspende nunca, así que se acabarían en unos 16 días. Y el histórico llenaría el GB en unos 7 meses.
  - Oracle Always Free: en 2026 bajó a 2 OCPU y 12 GB. Pide tarjeta, suele quedarse sin capacidad para crear VMs ARM y puede reclamar las VMs que pasan 7 días con poco uso, que es justo lo que hace anden.
  - Google Cloud e2-micro: gratis con tarjeta, solo en EE. UU. y con 1 GB de RAM para la JVM y PostgreSQL juntos.
  - Un VPS de Hetzner: unos 6 € al mes con IPv4 después de la subida de junio de 2026.
  - Mi PC, publicado con un túnel:
    - los *quick tunnels* de Cloudflare no admiten SSE (el mapa no se actualizaría) y cambian de dirección en cada arranque;
    - un túnel con nombre de Cloudflare funciona bien, pero necesita un dominio propio.
  - Tailscale Funnel: gratis para uso personal, con una dirección fija `*.ts.net` y HTTPS incluido. Está en beta y su documentación no dice nada de SSE.
- **Decisión:** anden corre en mi PC con Docker y lo publico con Tailscale Funnel.
  - Antes de decidirlo lo probé de verdad. Publiqué el backend con Funnel y me conecté desde fuera de la tailnet, resolviendo el nombre con DNS público:
    - el flujo SSE aguantó abierto, con un estado completo cada 30 s y el `ping` cada 15 s;
    - las peticiones tardan entre 0,25 y 0,36 s;
    - `/api/live` de toda España (206 KB) tarda 0,31 s;
    - la primera petición tardó 21 s, porque Tailscale emitió el certificado en ese momento.
  - La base de datos va en el disco del PC, así que el tamaño del histórico deja de ser un problema.
- **Consecuencias:**
  - el histórico solo crece mientras el PC está encendido. Los días con el PC apagado quedan con huecos o a medias, y la página de puntualidad ya enseña cuántas salidas vi de las previstas (D-028);
  - todo va en Docker con reinicio automático, para que vuelva solo cuando se enciende el PC;
  - la imagen del backend sigue siendo la de D-025, así que si algún día paso a un VPS, el cambio es el sitio, no la aplicación;
  - Funnel solo abre el puerto 443 de un servicio local, y el resto del PC no queda expuesto;
  - el plan gratuito de Tailscale es para uso no comercial, y anden lo es.

## D-031 · Imágenes, despliegue continuo y CodeQL
- **Fecha:** 2026-12-10 · **Estado:** Aceptada · **Sustituye a:** cómo se sirve la web en D-025
- **Contexto:** el #13 pide imágenes en GHCR, un `compose` de producción, despliegue continuo desde GitHub Actions, HTTPS y CodeQL. Con D-030 anden corre en mi PC, al que GitHub no puede llegar, y el HTTPS ya lo pone Tailscale Funnel. En D-025 dejé pendiente cómo servir la web en producción.
- **Opciones:**
  - Para servir la web: nginx, Caddy, o que el backend sirva los ficheros estáticos.
  - Para desplegar: un *runner* de GitHub en mi PC, que GitHub empuje por SSH, o que el PC consulte cada poco si hay imágenes nuevas.
- **Decisión:**
  - Una imagen `anden-web`, con el build de Vite servido por Caddy 2.11:
    - Caddy también reenvía `/api` al backend, así que el navegador ve un solo origen, como en desarrollo (D-021);
    - de Actuator solo deja pasar `/actuator/health`, y el resto (métricas) devuelve 404;
    - comprime todo menos el flujo SSE, que tiene que salir según se escribe (con gzip, `/api/live` baja de 206 KB a 13 KB);
    - los ficheros de `/assets` (con hash en el nombre) se cachean un año, y el resto se revalida siempre;
    - Caddy corre como `nobody`.
  - Elegí Caddy y no nginx porque con Caddy el SSE pasa sin configurar nada, y con nginx habría que acordarse de quitar el *buffering*. Que el backend sirviera la web mezclaría el build del frontend con el de Maven.
  - El workflow `Images` construye las dos imágenes con cada cambio en `main` y las publica en GHCR con las etiquetas `main` y `sha-…`. Una release añade también su versión y `latest`.
  - `infra/docker-compose.prod.yml` levanta todo con `restart: unless-stopped`:
    - la base de datos va en un volumen y no publica su puerto;
    - el backend, con 512 MB de heap como en D-010;
    - la web escucha solo en `127.0.0.1:8088`, y desde ahí la publica Funnel;
    - la contraseña de la BD va en `infra/.env`, que git ignora.
  - El despliegue continuo funciona al revés: un contenedor `updater` (`docker:29-cli`) baja cada 5 minutos las imágenes de `main` y, si han cambiado, recrea el backend y la web. Así:
    - un *runner* propio en un repo público podría acabar ejecutando código de un PR ajeno en mi PC, y lo descarté;
    - empujar por SSH obligaría a abrir el PC a internet;
    - el `updater` necesita el socket de Docker, pero solo ejecuta su propio script, y al limpiar imágenes solo borra las de anden.
  - Los E2E usan ya la imagen de la web en lugar de `vite preview`. El navegador y el `global-setup` entran por Caddy, igual que en producción, y así compruebo también que el SSE atraviesa el proxy.
  - El workflow `CodeQL` analiza Java (sin compilar, `build-mode: none`), TypeScript y los workflows, en cada PR, en `main` y una vez a la semana.
- **Consecuencias:**
  - un cambio integrado en `main` llega a la web en unos 10 minutos: lo que tardan las imágenes más la siguiente vuelta del `updater`;
  - si una imagen rota pasara el CI, el `updater` la desplegaría. Para volver atrás basta con fijar en el `compose` una etiqueta `sha-…` anterior;
  - Dependabot también vigila el `Dockerfile` de la web.

## D-032 · Rediseño del mapa y de la web
- **Fecha:** 2026-12-10 · **Estado:** Aceptada · **Sustituye a:** cómo se pintan los trenes en D-022
- **Contexto:** el mapa volvía a encuadrar el núcleo con cada actualización y te quitaba el zoom cada 30 s. Los trenes eran puntos que saltaban de golpe a su nueva posición, y la web tenía un aspecto muy básico.
- **Opciones:**
  - Trenes: marcadores de React con un SVG, o un icono dentro de una capa de MapLibre.
  - Movimiento: animar en MapLibre con `setData` a cada fotograma, o calcular una predicción de dónde estará el tren entre lecturas.
  - Tipografía: Inter desde Google Fonts, servida por la propia web, o la del sistema.
- **Decisión:**
  - El mapa solo vuelve a encuadrar cuando cambia la zona, es decir, al cambiar de núcleo. Comparo las coordenadas y no el objeto, que se crea de nuevo en cada render.
  - Cada tren es un pictograma de tren sobre un círculo. El círculo sigue diciendo el retraso con su color y el borde la línea, como en D-022. El pictograma lo dibujo con un `canvas` al cargar el mapa, así que no hay ficheros que descargar, y sigue siendo una capa de MapLibre, que va bien con cientos de trenes. Sobre ámbar va en oscuro, porque en blanco no se lee.
  - Tras cada actualización los trenes se deslizan durante 1,5 s desde donde estaban hasta donde dice Renfe. No me invento posiciones entre lecturas: el tren se mueve hasta un dato real y se queda ahí. Si el salto pasa de 5 km (un fallo del GPS o un tren que acaba de aparecer), va directo. Con «reducir movimiento» activado en el sistema, también va directo.
  - Las estaciones aparecen al acercarse, y sus nombres un poco más cerca. Las líneas llevan un borde blanco para que se lean como vía.
  - Inter con `@fontsource-variable/inter` (licencia OFL), servida desde la propia web. Con Google Fonts el navegador de cada visitante haría una petición a Google.
  - Cabecera oscura con un logotipo propio, controles flotando sobre el mapa y tarjetas redondeadas en el resto de páginas. Los colores de anden son un azul y tinta, sin nada de la identidad visual de Renfe (ver `docs/DATA_SOURCES.md`).
  - En el móvil la leyenda se abre con un botón, el panel del tren sale abajo y se quitan los botones de zoom, porque ahí se usan dos dedos.
- **Consecuencias:**
  - la fuente añade unos 48 KB (woff2, solo el alfabeto latino) a la primera visita;
  - el deslizamiento son 90 fotogramas cada 30 s que regeneran el GeoJSON de los trenes; con 130 trenes en Rodalies no se nota;
  - el mapa de verdad no se puede probar con jsdom (D-022): el movimiento tiene tests unitarios, y el pictograma y el encuadre los prueban los E2E y una revisión a ojo.

## D-033 · Límites entre módulos con ArchUnit
- **Fecha:** 2026-12-10 · **Estado:** Aceptada
- **Contexto:** desde el principio `docs/ARCHITECTURE.md` decía que los límites entre módulos los comprobaba ArchUnit, pero nunca lo añadí. La tabla de dependencias solo se cumplía porque tenía cuidado.
- **Opciones:** ArchUnit, Spring Modulith (que exige su propia estructura de paquetes y eventos), o quitar la promesa de la documentación.
- **Decisión:** ArchUnit 1.5.1, solo en los tests. `ArchitectureTest` comprueba tres reglas sobre las clases compiladas:
  - cada módulo solo usa los que dice la tabla de `docs/ARCHITECTURE.md`, y a `api` no lo usa nadie;
  - no hay ciclos entre módulos;
  - los tipos de protobuf no salen de `gtfs.realtime` (D-015).
  `config` y la clase de arranque los usan todos, así que quedan fuera.
- **Consecuencias:**
  - al escribir las reglas vi que `punctuality` también usa `gtfs.realtime`: lee el estado del tren, que llega dentro de `LiveTrain`. No es un error, así que lo he puesto en la tabla;
  - lo probé metiendo a propósito una dependencia prohibida y un tipo de protobuf fuera de su módulo, y fallaron las tres reglas;
  - si un cambio necesita una dependencia nueva entre módulos, tendré que tocar a la vez la regla y la tabla.

## D-034 · Arranque con el PC y consumo en reposo
- **Fecha:** 2026-12-10 · **Estado:** Aceptada
- **Contexto:** anden corre en mi PC (D-030), que también uso para todo lo demás, así que tiene que volver solo al encenderlo y gastar lo menos posible mientras tanto. Medí cinco minutos de la producción en reposo, sin visitas. La VM de Docker gastaba 17,2 s de CPU (un 5,7 % de un núcleo), pero los contenedores solo sumaban 5,7 s: el resto se iba en Docker, sobre todo arrancando los healthchecks, uno cada 10 s en tres contenedores. El backend ocupaba 407 MB con solo 48 MB de heap en uso.
- **Opciones:**
  - Healthchecks: dejarlos cada 10 s, quitarlos, o espaciarlos sin retrasar a quien espera a que un contenedor esté listo.
  - Memoria del backend: bajar el `-Xmx`, cambiar de recolector o ajustar cómo crece el heap.
  - En la web: mantener el flujo SSE abierto siempre, o cerrarlo cuando no se ve la página.
- **Decisión:**
  - Los healthchecks de la BD, el backend y la web se hacen cada 2 s mientras arrancan (`start_interval`) y cada minuto después. Así el `updater`, los E2E y el `depends_on` siguen sin esperar de más. Docker no reinicia los contenedores que fallan el healthcheck, así que comprobarlo más a menudo no me daba nada.
  - El backend usa el recolector serie y empieza con 64 MB de heap. Con G1, y sobre todo con el heap inicial por defecto (1/64 de la memoria que ve el contenedor, 367 MB en este PC), reservaba y llenaba mucho más de lo que usa. El `-Xmx512m` de D-010 se queda: es el techo para la importación diaria.
  - `MALLOC_ARENA_MAX=2` en la imagen, porque glibc abre una arena por núcleo y el PC tiene 16.
  - En producción el backend tiene 2 núcleos (`cpus: 2`). La JVM dimensiona sus hilos con eso (de 56 a 32) y la importación no puede llevarse el PC por delante.
  - La web cierra el flujo SSE cuando la pestaña lleva un minuto oculta y lo vuelve a abrir al volver, conservando los últimos datos. El servidor empieza cada flujo con el estado actual (D-016), así que no se pierde nada. El panel de salidas y los avisos ya dejaban de pedirse en segundo plano (TanStack Query).
  - No toco PostgreSQL: escribe unos 80 KB de WAL por minuto y ocupa unos 45 MB, y ajustarlo no compensa.
- **Consecuencias:**
  - en los mismos cinco minutos, la VM pasa de 17,2 s a 11,1 s de CPU; la web, de 1,0 s a 0,2 s; la BD, de 1,8 s a 0,6 s, y el backend, de 2,6 s a 1,7 s;
  - el backend pasa de 407 MB a 243 MB, con 9 recolecciones en 9 minutos que suman 71 ms;
  - un contenedor que deja de responder tarda hasta 3 minutos en salir como `unhealthy`, en lugar de 30 s;
  - reiniciando Docker Desktop (lo mismo que pasa al encender el PC), la web responde por Funnel con trenes a los 14 s, sin ningún reinicio fallido: el backend llega a conectar con la BD a la primera aunque Docker arranca todos los contenedores a la vez, sin esperar al `depends_on`. PostgreSQL se apaga limpio al parar Docker;
  - todo depende de que alguien inicie sesión en Windows: Docker Desktop arranca al iniciar sesión, y Tailscale también está ligado al usuario. Si Windows se reinicia solo para actualizarse y se queda en la pantalla de inicio de sesión, la web no vuelve hasta que entro.
