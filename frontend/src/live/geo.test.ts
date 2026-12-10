import { describe, expect, it } from 'vitest'
import { stops, train } from '../test/fixtures'
import { boundsOf, sameBounds, stopsToGeoJson, trainsToGeoJson } from './geo'

describe('trainsToGeoJson', () => {
  it('places each train with its delay level and line colour', () => {
    const late = train({ delay: 400 })
    const unknown = train({
      tripId: 'other',
      line: null,
      delay: null,
      lat: 38,
      lon: -1,
    })

    expect(trainsToGeoJson([late, unknown]).features).toEqual([
      {
        type: 'Feature',
        geometry: { type: 'Point', coordinates: [-3.6892, 40.4066] },
        properties: {
          tripId: '1040L23731C5',
          level: 'very_late',
          lineColor: '#FCB30C',
        },
      },
      {
        type: 'Feature',
        geometry: { type: 'Point', coordinates: [-1, 38] },
        properties: { tripId: 'other', level: 'unknown', lineColor: '#ffffff' },
      },
    ])
  })
})

describe('boundsOf', () => {
  it('surrounds every station', () => {
    expect(boundsOf(stops)).toEqual([
      [-3.8323, 40.2533],
      [-3.6892, 40.4066],
    ])
  })

  it('is null without stations', () => {
    expect(boundsOf([])).toBeNull()
  })
})

describe('stopsToGeoJson', () => {
  it('places each station with its name', () => {
    expect(stopsToGeoJson(stops).features[0]).toEqual({
      type: 'Feature',
      geometry: { type: 'Point', coordinates: [-3.6892, 40.4066] },
      properties: { id: '18000', name: 'Madrid-Atocha Cercanías' },
    })
  })
})

describe('sameBounds', () => {
  it('compares the area, not the object', () => {
    expect(sameBounds(boundsOf(stops), boundsOf(stops))).toBe(true)
    expect(sameBounds(boundsOf(stops), boundsOf(stops.slice(1)))).toBe(false)
    expect(sameBounds(null, null)).toBe(true)
  })
})
