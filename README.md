# anden

**Cercanías de Renfe en tiempo real y un histórico propio de puntualidad**, construido con datos abiertos oficiales (GTFS y GTFS-Realtime).

> 🚧 En construcción. Hoja de ruta en [Milestones](../../milestones) y decisiones técnicas en [DECISIONS.md](DECISIONS.md).

## Qué hace
- **Mapa en vivo**: todos los trenes de Cercanías de España moviéndose, coloreados según su retraso.
- **Panel de estación**: próximas salidas con la hora prevista y el retraso real, como la pantalla del andén.
- **Puntualidad**: ranking de líneas y estaciones, mapa de calor por franja horaria y evolución diaria, calculados a partir de un histórico que la aplicación va acumulando.
- **Incidencias** vigentes publicadas por Renfe.

## Por qué es interesante
- **Datos reales y vivos**: el feed de Renfe se lee cada 30 s (~400 trenes a la vez).
- **Un dataset que no existe**: Renfe publica el estado actual, no el histórico. anden lo registra y lo agrega.
- **Hecho para infraestructura modesta**: carga solo la ventana de horarios necesaria y agrega el histórico, para funcionar en una base de datos gratuita de 1 GB.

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

Más detalle en [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md).

## Stack
| Capa | Tecnología |
|---|---|
| Backend | Java 21 · Spring Boot 4 · Spring JDBC · Flyway · Server-Sent Events · Micrometer |
| Datos | PostgreSQL 17 (particionado nativo) |
| Frontend | React 19 · TypeScript · Vite · TanStack Query · MapLibre GL · Tailwind |
| Calidad | JUnit 5 · Testcontainers · WireMock · ArchUnit · Vitest · Playwright |
| Entrega | GitHub Actions · Docker · release-please · Dependabot · CodeQL · gitleaks |

## Desarrollo
Requisitos: Java 21, Node 22+ y Docker.

```bash
npm install   # instala el hook que valida los mensajes de commit
```

Backend (API en `http://localhost:8080`):

```bash
docker compose -f infra/docker-compose.yml up -d db
cd backend && ./mvnw spring-boot:run
```

Frontend (web en `http://localhost:5173`; redirige `/api` al backend):

```bash
cd frontend
npm install
npm run dev
npm test        # Vitest; npm run lint, npm run format y npm run build
```

## Cómo se trabaja en este repo
- `main` siempre desplegable; cada cambio entra por pull request con el CI en verde.
- [Conventional Commits](https://www.conventionalcommits.org/), validados con commitlint.
- Versionado SemVer y `CHANGELOG.md` automáticos con release-please.
- Las decisiones técnicas, con sus alternativas, quedan en [DECISIONS.md](DECISIONS.md).

## Datos y atribución
**Origen de los datos: Renfe Operadora** ([data.renfe.com](https://data.renfe.com/)), bajo licencia [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/). Las estadísticas de puntualidad son elaboración propia a partir de esos datos. anden es un proyecto independiente, sin relación con Renfe. Las condiciones de uso y la verificación de cada fuente están en [docs/DATA_SOURCES.md](docs/DATA_SOURCES.md).

## Licencia
Código bajo licencia [MIT](LICENSE). Los datos de terceros mantienen su propia licencia.
