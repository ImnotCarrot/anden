import type { FeatureCollection, Point } from 'geojson'
import type { Train } from '../api/live'
import type { Stop } from '../api/stops'
import { delayLevel, type DelayLevel } from './delay'

export type Bounds = [[number, number], [number, number]]

/** Peninsula, Balearic Islands excluded: Cercanías does not run there. */
export const SPAIN: Bounds = [
  [-9.5, 35.9],
  [3.4, 43.9],
]

export interface TrainProperties {
  tripId: string
  level: DelayLevel
  lineColor: string
}

export function trainsToGeoJson(
  trains: Train[],
): FeatureCollection<Point, TrainProperties> {
  return {
    type: 'FeatureCollection',
    features: trains.map((train) => ({
      type: 'Feature',
      geometry: { type: 'Point', coordinates: [train.lon, train.lat] },
      properties: {
        tripId: train.tripId,
        level: delayLevel(train),
        lineColor: train.line?.color ?? '#ffffff',
      },
    })),
  }
}

/** The box around a núcleo's stations, or null if it has none. */
export function boundsOf(stops: Stop[]): Bounds | null {
  if (stops.length === 0) return null
  let west = Infinity
  let south = Infinity
  let east = -Infinity
  let north = -Infinity
  for (const { lat, lon } of stops) {
    west = Math.min(west, lon)
    east = Math.max(east, lon)
    south = Math.min(south, lat)
    north = Math.max(north, lat)
  }
  return [
    [west, south],
    [east, north],
  ]
}

export function stopsToGeoJson(
  stops: Stop[],
): FeatureCollection<Point, { id: string; name: string }> {
  return {
    type: 'FeatureCollection',
    features: stops.map((stop) => ({
      type: 'Feature',
      geometry: { type: 'Point', coordinates: [stop.lon, stop.lat] },
      properties: { id: stop.id, name: stop.name },
    })),
  }
}

/** Same area, whether or not it is the same object. */
export function sameBounds(a: Bounds | null, b: Bounds | null): boolean {
  return JSON.stringify(a) === JSON.stringify(b)
}
