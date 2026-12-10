/** Body of GET /api/live and of each `snapshot` event of /api/live/stream. */
export interface LiveResponse {
  takenAt: string
  /** When Renfe produced the positions; null before the first read. */
  positionsAt: string | null
  nucleo: string | null
  trains: Train[]
}

/** Renfe's cycle at every stop: incoming, stopped, departed. */
export type TrainStatus = 'incoming' | 'stopped' | 'departed'

export interface Train {
  tripId: string
  nucleo: string
  /** Null when the train is not in the imported schedule. */
  line: Line | null
  destination: string | null
  vehicle: { id: string; label: string | null }
  lat: number
  lon: number
  status: TrainStatus
  stop: { id: string; name: string | null } | null
  scheduledAt: string | null
  /** Seconds as reported by Renfe; null if it does not say yet. */
  delay: number | null
  expectedAt: string | null
  canceled: boolean
  positionAt: string | null
}

export interface Line {
  id: string
  name: string
  color: string | null
  textColor: string | null
}

export const LIVE_EVENT = 'snapshot'

export function liveStreamUrl(nucleo: string): string {
  return `/api/live/stream?nucleo=${encodeURIComponent(nucleo)}`
}
