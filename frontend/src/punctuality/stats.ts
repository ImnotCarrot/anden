import type { Stats } from '../api/punctuality'

/** Below this many departures seen, a line or station is not ranked. */
export const MIN_OBSERVED = 20

/** Periods offered on the page, in days ending yesterday. */
export const PERIODS = [7, 30, 90] as const
export type Period = (typeof PERIODS)[number]
export const DEFAULT_PERIOD: Period = 30

/** Share of the departures seen that left on time (0-1); null if none was seen. */
export function onTimeShare(stats: Stats): number | null {
  return stats.observed === 0 ? null : stats.onTime / stats.observed
}

/** Share of the scheduled departures that anden saw; null if unknown. */
export function coverage(stats: Stats): number | null {
  if (stats.scheduled === null || stats.scheduled === 0) return null
  return Math.min(1, stats.observed / stats.scheduled)
}

/**
 * Most punctual first: by share on time, then by mean delay, then by how many
 * departures were seen. Groups with fewer than MIN_OBSERVED are left out.
 */
export function rank<T extends { stats: Stats }>(groups: T[]): T[] {
  return groups
    .filter((g) => g.stats.observed >= MIN_OBSERVED)
    .sort(
      (a, b) =>
        onTimeShare(b.stats)! - onTimeShare(a.stats)! ||
        a.stats.meanDelay! - b.stats.meanDelay! ||
        b.stats.observed - a.stats.observed,
    )
}

const percent = new Intl.NumberFormat('es-ES', {
  style: 'percent',
  maximumFractionDigits: 0,
})

const integer = new Intl.NumberFormat('es-ES')

/** "82 %", or "—" when there is nothing to divide. */
export function formatShare(share: number | null): string {
  return share === null ? '—' : percent.format(share)
}

export function formatCount(n: number): string {
  return integer.format(n)
}

/** "45 s", "2 min 10 s", "-30 s" (early), or "—". */
export function formatSeconds(seconds: number | null): string {
  if (seconds === null) return '—'
  const sign = seconds < 0 ? '-' : ''
  const abs = Math.abs(Math.round(seconds))
  if (abs < 60) return `${sign}${abs} s`
  const minutes = Math.floor(abs / 60)
  const rest = abs % 60
  return `${sign}${minutes} min${rest ? ` ${rest} s` : ''}`
}

const shortDate = new Intl.DateTimeFormat('es-ES', {
  day: 'numeric',
  month: 'short',
  timeZone: 'UTC',
})

const longDate = new Intl.DateTimeFormat('es-ES', {
  weekday: 'long',
  day: 'numeric',
  month: 'long',
  timeZone: 'UTC',
})

/** "9 dic" for a service date (YYYY-MM-DD). */
export function formatDay(date: string): string {
  return shortDate.format(new Date(`${date}T00:00:00Z`))
}

/** "miércoles, 9 de diciembre" for a service date. */
export function formatLongDay(date: string): string {
  return longDate.format(new Date(`${date}T00:00:00Z`))
}

export const WEEKDAYS = [
  'Lunes',
  'Martes',
  'Miércoles',
  'Jueves',
  'Viernes',
  'Sábado',
  'Domingo',
] as const
