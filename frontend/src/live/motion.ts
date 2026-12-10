import type { Train } from '../api/live'

/** How long a train takes to glide to its new position after an update. */
export const GLIDE_MS = 1500

/**
 * Beyond this a train jumps instead of gliding: it is a GPS glitch or the
 * train has just appeared, and drawing it across the map would be wrong.
 */
export const MAX_GLIDE_KM = 5

export type Position = [lon: number, lat: number]

/** Smooth start and end, so the movement does not look mechanical. */
export function easeInOut(t: number): number {
  const x = Math.min(1, Math.max(0, t))
  return x < 0.5 ? 4 * x * x * x : 1 - (-2 * x + 2) ** 3 / 2
}

/** Distance in km, good enough for a few km (equirectangular projection). */
export function distanceKm([lon1, lat1]: Position, [lon2, lat2]: Position) {
  const rad = Math.PI / 180
  const x = (lon2 - lon1) * rad * Math.cos(((lat1 + lat2) / 2) * rad)
  const y = (lat2 - lat1) * rad
  return Math.sqrt(x * x + y * y) * 6371
}

/**
 * The trains on their way from where they were drawn (`from`) to where Renfe
 * says they are, at progress `t` (0 to 1, already eased). New trains and long
 * jumps go straight to their position.
 */
export function inBetween(
  from: ReadonlyMap<string, Position>,
  trains: Train[],
  t: number,
): Train[] {
  return trains.map((train) => {
    const start = from.get(train.tripId)
    const end: Position = [train.lon, train.lat]
    if (!start || t >= 1 || distanceKm(start, end) > MAX_GLIDE_KM) {
      return train
    }
    return {
      ...train,
      lon: start[0] + (end[0] - start[0]) * t,
      lat: start[1] + (end[1] - start[1]) * t,
    }
  })
}

export function positionsOf(trains: Train[]): Map<string, Position> {
  return new Map(trains.map((t) => [t.tripId, [t.lon, t.lat]]))
}
