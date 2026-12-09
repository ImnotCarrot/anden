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

const dateTime = new Intl.DateTimeFormat('es-ES', {
  day: 'numeric',
  month: 'short',
  hour: '2-digit',
  minute: '2-digit',
  timeZone: 'Europe/Madrid',
})

/** Time in Spain (where the trains run), whatever the browser's zone. */
export function formatTime(instant: string | null, seconds = false): string {
  if (instant === null) return '—'
  return (seconds ? clockWithSeconds : clock).format(new Date(instant))
}

/** Day and time in Spain, e.g. "9 dic, 18:04". */
export function formatDateTime(instant: string): string {
  return dateTime.format(new Date(instant))
}
