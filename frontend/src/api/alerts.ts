import { queryOptions } from '@tanstack/react-query'
import { getJson } from './client'

/** GET /api/alerts (AlertController.AlertsResponse). */
export interface AlertsResponse {
  /** When Renfe produced the notices; null before the first read. */
  feedTimestamp: string | null
  alerts: Alert[]
}

export interface Alert {
  id: string
  activeSince: string | null
  activeUntil: string | null
  /** GTFS-RT cause in lower case; Renfe rarely fills it. */
  cause: string | null
  effect: string | null
  header: string | null
  /** Renfe's text, unchanged. */
  description: string | null
  nucleos: string[]
  lines: AlertLine[]
  stops: AlertStop[]
}

export interface AlertLine {
  nucleo: string
  name: string
  color: string | null
  textColor: string | null
  routeIds: string[]
}

export interface AlertStop {
  id: string
  /** Null if the stop has no service in the current schedule. */
  name: string | null
  nucleos: string[]
}

export type AlertFilter = { nucleo: string } | { stop: string }

export const alertsQuery = (filter: AlertFilter) =>
  queryOptions({
    queryKey: ['alerts', filter],
    queryFn: ({ signal }) =>
      getJson<AlertsResponse>(
        `/api/alerts?${new URLSearchParams(filter).toString()}`,
        { signal },
      ),
    refetchInterval: 60_000,
  })
