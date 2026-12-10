import { queryOptions } from '@tanstack/react-query'
import { getJson } from './client'

/** GET /api/punctuality (PunctualityController.PunctualityResponse). */
export interface PunctualityResponse {
  nucleo: string | null
  /** First and last service date of the range, as YYYY-MM-DD. */
  from: string
  to: string
  /** Days of the range already aggregated; 0 if none yet. */
  aggregatedDays: number
  /** First and last day aggregated, of any núcleo; null if none yet. */
  available: { first: string; last: string } | null
  summary: Stats
  /** In the order of the schedule, not ranked. */
  lines: LineStats[]
  /** By name, not ranked. */
  stops: StopStats[]
  /** Only the weekday and hour pairs with departures. */
  hours: HourStats[]
  /** Every aggregated day of the range. */
  days: DayStats[]
}

/** Departures of a group. Delays in seconds. */
export interface Stats {
  /** Departures in the schedule; null if it was not loaded on those days. */
  scheduled: number | null
  /** Departures seen: on time (under 1 min), late (1 to 5) and very late. */
  observed: number
  onTime: number
  late: number
  veryLate: number
  /** Null if no departure was seen. */
  meanDelay: number | null
  maxDelay: number | null
}

export interface LineStats {
  nucleo: string
  name: string
  /** Null if the line is no longer in the schedule. */
  color: string | null
  textColor: string | null
  stats: Stats
}

export interface StopStats {
  id: string
  /** Null if the station is no longer in the schedule. */
  name: string | null
  stats: Stats
}

export interface HourStats {
  /** 1 (Monday) to 7 (Sunday). */
  weekday: number
  /** Hour of the scheduled departure, Madrid time. */
  hour: number
  stats: Stats
}

export interface DayStats {
  date: string
  stats: Stats
}

/**
 * The last `days` service dates up to yesterday. The server decides what
 * yesterday is: the browser's clock may be in another zone or just wrong.
 */
export const punctualityQuery = (nucleo: string, days: number) =>
  queryOptions({
    queryKey: ['punctuality', nucleo, days],
    queryFn: ({ signal }) =>
      getJson<PunctualityResponse>(
        `/api/punctuality?${new URLSearchParams({ nucleo, days: String(days) }).toString()}`,
        { signal },
      ),
    // The aggregates change once a night.
    staleTime: 10 * 60 * 1000,
  })
