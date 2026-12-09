const clock = new Intl.DateTimeFormat('es-ES', {
  hour: '2-digit',
  minute: '2-digit',
  timeZone: 'Europe/Madrid',
})

const clockWithSeconds = new Intl.DateTimeFormat('es-ES', {
  hour: '2-digit',
  minute: '2-digit',
  second: '2-digit',
  timeZone: 'Europe/Madrid',
})

/** Time in Spain (where the trains run), whatever the browser's zone. */
export function formatTime(instant: string | null, seconds = false): string {
  if (instant === null) return '—'
  return (seconds ? clockWithSeconds : clock).format(new Date(instant))
}
