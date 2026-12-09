import { queryOptions } from '@tanstack/react-query'
import type { StyleSpecification } from 'maplibre-gl'
import { getJson } from '../api/client'

/** OpenFreeMap, free and without keys (docs/DATA_SOURCES.md). */
export const STYLE_URL = 'https://tiles.openfreemap.org/styles/positron'

/**
 * The style labels places with their English name (`name_en`) when there is
 * one. OpenMapTiles also carries `name:es`, so ask for that instead.
 */
export function inSpanish<T>(value: T): T {
  if (!Array.isArray(value)) {
    if (value !== null && typeof value === 'object') {
      return Object.fromEntries(
        Object.entries(value).map(([key, inner]) => [key, inSpanish(inner)]),
      ) as T
    }
    return value
  }
  if (value.length === 2 && value[0] === 'get' && value[1] === 'name_en') {
    return ['get', 'name:es'] as T
  }
  return value.map(inSpanish) as T
}

export const mapStyleQuery = queryOptions({
  queryKey: ['map-style'],
  queryFn: async ({ signal }) =>
    inSpanish(await getJson<StyleSpecification>(STYLE_URL, { signal })),
  staleTime: Infinity,
  retry: false,
})
