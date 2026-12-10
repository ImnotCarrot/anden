// The backend imports the schedule in the background and reads the feeds every
// 30 s: wait until the live trains carry their line, or every test would race it.
// It asks through the web, as the browser does.
const BACKEND = process.env.BASE_URL ?? 'http://localhost:8088'
const TIMEOUT_MS = 180_000

export default async function waitForBackend() {
  const deadline = Date.now() + TIMEOUT_MS
  let last = 'no answer'
  while (Date.now() < deadline) {
    try {
      const response = await fetch(`${BACKEND}/api/live?nucleo=10`)
      if (response.ok) {
        const live = (await response.json()) as {
          trains: { line: unknown }[]
        }
        const withLine = live.trains.filter((train) => train.line).length
        if (withLine > 0) return
        last = `${live.trains.length} trains, none with a line yet`
      } else {
        last = `HTTP ${response.status}`
      }
    } catch (error) {
      last = String(error)
    }
    await new Promise((resolve) => setTimeout(resolve, 2_000))
  }
  throw new Error(
    `Backend not ready at ${BACKEND} after ${TIMEOUT_MS / 1000} s (${last}). ` +
      'Start it with: docker compose -f infra/docker-compose.e2e.yml up -d --build --wait',
  )
}
