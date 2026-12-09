import { queryOptions } from '@tanstack/react-query'
import type { FeatureCollection, LineString } from 'geojson'
import { getJson } from './client'

/** Properties of each line of GET /api/shapes (NetworkController.ShapeProperties). */
export interface ShapeProperties {
  nucleo: string
  line: string
  color: string | null
  textColor: string | null
}

export type Shapes = FeatureCollection<LineString, ShapeProperties>

export const shapesQuery = (nucleo: string) =>
  queryOptions({
    queryKey: ['shapes', nucleo],
    queryFn: ({ signal }) =>
      getJson<Shapes>(`/api/shapes?nucleo=${encodeURIComponent(nucleo)}`, {
        signal,
      }),
    // Shapes only change with the daily schedule import.
    staleTime: 60 * 60 * 1000,
  })
