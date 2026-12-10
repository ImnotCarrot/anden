# anden

Cercanías de Renfe en tiempo real y un histórico propio de puntualidad, hecho con los datos abiertos oficiales de Renfe (GTFS y GTFS-Realtime).

**Demo:** https://desktop-4h20v7j.tail27c6a7.ts.net

La demo corre en mi PC (D-030), así que si está apagado no responde. Para verlo en el tuyo basta un comando: ver [Cómo arrancarlo](#cómo-arrancarlo).

![Mapa en vivo de Madrid con un tren seleccionado](docs/img/mapa.png)

## Qué hace
- Un mapa en vivo con los trenes de Cercanías de cada núcleo, coloreados según su retraso y sobre el trazado de sus líneas.
- Un panel por estación con las próximas salidas, la hora prevista y el retraso real, como la pantalla del andén.
- Estadísticas de puntualidad: ranking de líneas y estaciones, un mapa de calor por día de la semana y hora, y la evolución día a día, a partir de un histórico que la aplicación va guardando.
- Las incidencias que Renfe tiene publicadas en cada momento.

<p>
  <img src="docs/img/estacion.png" alt="Panel de salidas de Madrid-Atocha Cercanías con un aviso de la C5" width="62%">
  <img src="docs/img/mapa-movil.png" alt="Mapa de Rodalies de Catalunya en el móvil" width="30%">
</p>

## Por qué lo hice
- Quería trabajar con datos reales y vivos: leo el feed de Renfe cada 30 s, con unos 400 trenes circulando a la vez.
- Renfe publica el estado actual, pero no un histórico. anden lo va registrando y agregando, así que acaba teniendo datos que no hay en ningún otro sitio.
- Quería que funcionara con poca infraestructura: cargo solo la ventana de horarios que necesito, agrego el histórico (unos 2,7 MB al día) y todo cabe en un PC normal, con unos 750 MB de RAM.

## Arquitectura

```mermaid
flowchart LR
  subgraph Renfe["Renfe Data (abierto)"]
    S["GTFS estático<br/>(zip diario)"]
    RT["GTFS-Realtime<br/>posiciones · retrasos · avisos"]
  end
  subgraph Backend["backend · Spring Boot"]
    I["Importador de horarios<br/>(ventana de 3 días)"]
    P["Lector de tiempo real<br/>(cada 30 s)"]
    L["Estado en vivo<br/>+ SSE"]
    H["Puntualidad<br/>(observaciones + agregado nocturno)"]
    A["API REST"]
  end
  DB[("PostgreSQL")]
  W["web · Caddy<br/>React + MapLibre + Recharts"]
  U(("Navegador"))
  S --> I --> DB
  RT --> P --> L
  L --> H --> DB
  DB --> A
  L -- "Server-Sent Events" --> W
  A -- "JSON" --> W
  W -- "HTTPS (Tailscale Funnel)" --> U
```

Lo explico con más detalle en [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md).

## Stack
| Capa | Tecnología |
|---|---|
| Backend | Java 21 · Spring Boot 4 · Spring JDBC · Flyway · Server-Sent Events · Micrometer |
| Datos | PostgreSQL 17 (particionado nativo) |
| Frontend | React 19 · TypeScript · Vite · TanStack Query · MapLibre GL · Recharts · Tailwind |
| Calidad | JUnit 5 · Testcontainers · WireMock · ArchUnit · Vitest · Playwright |
| Entrega | GitHub Actions · Docker · release-please · Dependabot · CodeQL · gitleaks |

## Cómo arrancarlo
Con Docker basta un comando. Lee el tiempo real de Renfe de verdad, y la web queda en `http://localhost:8090`:

```bash
docker compose up
```

Usa las imágenes publicadas desde `main`. Con `docker compose up --build` las construye desde tu copia del repo.

Para desarrollar necesitas Java 21, Node 22 o superior y Docker:

```bash
npm install   # instala el hook que valida los mensajes de commit
```

Backend (la API queda en `http://localhost:8080`):

```bash
docker compose -f infra/docker-compose.yml up -d db
cd backend && ./mvnw spring-boot:run
```

Frontend (la web queda en `http://localhost:5173` y redirige `/api` al backend):

```bash
cd frontend
npm install
npm run dev
npm test        # Vitest; también npm run lint, npm run format y npm run build
```

Pruebas E2E con Playwright. El backend corre en Docker y lee una grabación del tiempo real servida por WireMock, así que no sale a la red:

```bash
docker compose -f infra/docker-compose.e2e.yml up -d --build --wait
cd e2e
npm install
npx playwright install chromium
npm test
```

## Cómo lo despliego
anden corre en mi PC con Docker, y lo publico con [Tailscale Funnel](https://tailscale.com/docs/features/tailscale-funnel), que también pone el HTTPS (D-030). GitHub no puede llegar a mi PC, así que el despliegue continuo funciona al revés (D-031):

```mermaid
flowchart LR
  M["merge en main"] --> GA["GitHub Actions<br/>CI + imágenes"] --> R[("GHCR")]
  R -- "cada 5 min" --> UP["updater<br/>(en mi PC)"] --> C["backend + web"]
```

```bash
cp infra/.env.example infra/.env   # y pon una contraseña
docker compose -f infra/docker-compose.prod.yml up -d
tailscale funnel --bg 8088
```

## Cómo trabajo en este repo
- `main` siempre se puede desplegar: cada cambio entra por pull request y con el CI en verde.
- Uso [Conventional Commits](https://www.conventionalcommits.org/) y los valido con commitlint.
- release-please lleva el versionado SemVer y el `CHANGELOG.md`.
- Apunto las decisiones técnicas, con las alternativas que barajé, en [DECISIONS.md](DECISIONS.md).

## Datos y atribución
Origen de los datos: Renfe Operadora ([data.renfe.com](https://data.renfe.com/)), con licencia [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/). Las estadísticas de puntualidad son de elaboración propia a partir de esos datos. anden es un proyecto independiente, sin relación con Renfe. Las condiciones de uso y lo que he comprobado de cada fuente están en [docs/DATA_SOURCES.md](docs/DATA_SOURCES.md).

## Licencia
El código tiene licencia [MIT](LICENSE). Los datos de terceros mantienen la suya.
