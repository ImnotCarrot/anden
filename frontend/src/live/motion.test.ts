import { describe, expect, it } from 'vitest'
import { train } from '../test/fixtures'
import { distanceKm, easeInOut, inBetween, positionsOf } from './motion'

describe('train motion', () => {
  const at = (tripId: string, lon: number, lat: number) =>
    train({ tripId, lon, lat })

  it('glides from where the train was drawn to where it is now', () => {
    const from = positionsOf([at('a', -3.7, 40.4)])

    const [halfway] = inBetween(from, [at('a', -3.68, 40.42)], 0.5)

    expect(halfway!.lon).toBeCloseTo(-3.69)
    expect(halfway!.lat).toBeCloseTo(40.41)
  })

  it('puts new trains, long jumps and the end straight on their position', () => {
    const from = positionsOf([at('jump', -3.7, 40.4), at('b', -3.7, 40.4)])
    const now = [
      at('new', -3.6, 40.3),
      // About 11 km north: a GPS glitch rather than a train moving.
      at('jump', -3.7, 40.5),
      at('b', -3.69, 40.4),
    ]

    expect(inBetween(from, now, 0.3).map((t) => [t.lon, t.lat])).toEqual([
      [-3.6, 40.3],
      [-3.7, 40.5],
      [expect.closeTo(-3.697), 40.4],
    ])
    expect(inBetween(from, now, 1)).toEqual(now)
  })

  it('measures short distances in km', () => {
    // One degree of latitude is about 111 km.
    expect(distanceKm([-3.7, 40], [-3.7, 41])).toBeCloseTo(111.2, 0)
    expect(distanceKm([0, 40], [1, 40])).toBeCloseTo(85.2, 0)
  })

  it('eases in and out', () => {
    expect(easeInOut(0)).toBe(0)
    expect(easeInOut(0.5)).toBe(0.5)
    expect(easeInOut(1)).toBe(1)
    expect(easeInOut(0.1)).toBeLessThan(0.1)
    expect(easeInOut(0.9)).toBeGreaterThan(0.9)
    expect(easeInOut(2)).toBe(1)
  })
})
