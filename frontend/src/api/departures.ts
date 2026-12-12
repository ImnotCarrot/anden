import { queryOptions } from '@tanstack/react-query'
import { getJson } from './client'
import type { Line } from './live'

/** GET /api/stops/{id}/departures (DepartureController.DeparturesResponse). */
export interface DeparturesResponse {
  stop: { id: string; name: string }
  generatedAt: string
  departures: Departure[]
}

export interface Departure {
  tripId: string
  nucleo: string
  line: Line | null
  destination: string | null
  scheduledAt: string
  /** Seconds; null when Renfe says nothing about the trip yet. */
  delay: number | null
  expectedAt: string
  canceled: boolean
  /** True if the delay or the cancellation comes from the realtime feed. */
  realtime: boolean
}

/** The board refreshes as often as the backend reads Renfe (D-015). */
export const BOARD_REFRESH_MS = 30_000

export const departuresQuery = (stop: string) =>
  queryOptions({
    queryKey: ['departures', stop],
    queryFn: ({ signal }) =>
      getJson<DeparturesResponse>(
        `/api/stops/${encodeURIComponent(stop)}/departures?limit=20`,
        { signal },
      ),
    refetchInterval: BOARD_REFRESH_MS,
  })
