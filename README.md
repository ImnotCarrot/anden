# anden

Cercanías de Renfe en tiempo real y un histórico propio de puntualidad, hecho con los datos abiertos oficiales de Renfe (GTFS y GTFS-Realtime).

> 🚧 Lo estoy construyendo. La hoja de ruta está en los [milestones](../../milestones) y las decisiones técnicas en [DECISIONS.md](DECISIONS.md).

## Qué hace
- Un mapa en vivo con los trenes de Cercanías de cada núcleo, coloreados según su retraso y sobre el trazado de sus líneas.
- Un panel por estación con las próximas salidas, la hora prevista y el retraso real, como la pantalla del andén.
- Estadísticas de puntualidad: ranking de líneas y estaciones, un mapa de calor por día de la semana y hora, y la evolución día a día, a partir de un histórico que la aplicación va guardando.
- Las incidencias que Renfe tiene publicadas en cada momento.

## Por qué lo hice
- Quería trabajar con datos reales y vivos: leo el feed de Renfe cada 30 s, con unos 400 trenes circulando a la vez.
- Renfe publica el estado actual, pero no un histórico. anden lo va registrando y agregando, así que acaba teniendo datos que no hay en ningún otro sitio.
- Quería que funcionara con poca infraestructura: cargo solo la ventana de horarios que necesito y agrego el histórico para que quepa en una base de datos gratuita de 1 GB.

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
    H["Puntualidad<br/>(observaciones + agregados)"]
    A["API REST"]
  end
  DB[("PostgreSQL")]
  F["frontend · React + MapLibre"]
  S --> I --> DB
  RT --> P --> L
  P --> H --> DB
  DB --> A
  L -- "Server-Sent Events" --> F
  A -- "JSON" --> F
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
Necesitas Java 21, Node 22 o superior y Docker.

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
anden corre en mi PC con Docker, y lo publico con [Tailscale Funnel](https://tailscale.com/docs/features/tailscale-funnel), que también pone el HTTPS (D-030). Las imágenes las construye GitHub Actions con cada cambio en `main` y las sube a GHCR. Un contenedor del propio `compose` las baja cada 5 minutos (D-031).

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
