import type { Train } from '../api/live'

/**
 * How a train is doing, for its colour on the map. Renfe gives the delay in
 * seconds and also reports early trains (negative delay).
 */
export type DelayLevel =
  'on_time' | 'late' | 'very_late' | 'unknown' | 'canceled'

/** From this delay a train counts as late (1 min) or very late (5 min). */
export const LATE_SECONDS = 60
export const VERY_LATE_SECONDS = 300

export function delayLevel(
  train: Pick<Train, 'delay' | 'canceled'>,
): DelayLevel {
  if (train.canceled) return 'canceled'
  if (train.delay === null) return 'unknown'
  if (train.delay >= VERY_LATE_SECONDS) return 'very_late'
  if (train.delay >= LATE_SECONDS) return 'late'
  return 'on_time'
}

export const DELAY_LEVELS: Record<
  DelayLevel,
  { label: string; color: string }
> = {
  on_time: { label: 'En hora', color: '#16a34a' },
  late: { label: 'De 1 a 5 min tarde', color: '#f59e0b' },
  very_late: { label: 'Más de 5 min tarde', color: '#dc2626' },
  unknown: { label: 'Sin datos de retraso', color: '#64748b' },
  canceled: { label: 'Cancelado', color: '#0f172a' },
}

/** "En hora", "3 min tarde", "2 min antes" or "Sin datos". Minutes are rounded down. */
export function formatDelay(delay: number | null): string {
  if (delay === null) return 'Sin datos'
  const minutes = Math.trunc(delay / 60)
  if (minutes === 0) return 'En hora'
  return minutes > 0 ? `${minutes} min tarde` : `${-minutes} min antes`
}
