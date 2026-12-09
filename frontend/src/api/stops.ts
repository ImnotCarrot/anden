import { queryOptions } from '@tanstack/react-query'
import { getJson } from './client'

/** GET /api/stops (NetworkController.StopResponse). */
export interface Stop {
  id: string
  name: string
  lat: number
  lon: number
  accessible: boolean | null
  nucleos: string[]
}

export const stopsQuery = (nucleo: string) =>
  queryOptions({
    queryKey: ['stops', nucleo],
    queryFn: ({ signal }) =>
      getJson<Stop[]>(`/api/stops?nucleo=${encodeURIComponent(nucleo)}`, {
        signal,
      }),
    staleTime: 60 * 60 * 1000,
  })
