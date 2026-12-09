import { queryOptions } from '@tanstack/react-query'
import { getJson } from './client'

/** GET /api/nucleos (NetworkController.NucleoResponse). */
export interface Nucleo {
  id: string
  name: string
  routes: number
  stops: number
}

export const nucleosQuery = queryOptions({
  queryKey: ['nucleos'],
  queryFn: ({ signal }) => getJson<Nucleo[]>('/api/nucleos', { signal }),
  // The network only changes with the daily schedule import.
  staleTime: 60 * 60 * 1000,
})
