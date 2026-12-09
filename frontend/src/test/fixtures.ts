import type { LiveResponse, Train } from '../api/live'
import type { Nucleo } from '../api/nucleos'
import type { Shapes } from '../api/shapes'
import type { Stop } from '../api/stops'

export const nucleos: Nucleo[] = [
  { id: '10', name: 'Madrid', routes: 39, stops: 95 },
  { id: '41', name: 'Murcia/Alicante', routes: 3, stops: 31 },
]

export const stops: Stop[] = [
  {
    id: '18000',
    name: 'Madrid-Atocha Cercanías',
    lat: 40.4066,
    lon: -3.6892,
    accessible: true,
    nucleos: ['10'],
  },
  {
    id: '35609',
    name: 'Humanes',
    lat: 40.2533,
    lon: -3.8323,
    accessible: true,
    nucleos: ['10'],
  },
]

export function train(overrides: Partial<Train> = {}): Train {
  return {
    tripId: '1040L23731C5',
    nucleo: '10',
    line: {
      id: '10T0017C5',
      name: 'C5',
      color: '#FCB30C',
      textColor: '#FFFFFF',
    },
    destination: 'Humanes',
    vehicle: { id: '23731', label: 'C5-23731-PLATF.(5)' },
    lat: 40.4066,
    lon: -3.6892,
    status: 'stopped',
    stop: { id: '18000', name: 'Madrid-Atocha Cercanías' },
    scheduledAt: '2026-12-09T17:02:00Z',
    delay: 180,
    expectedAt: '2026-12-09T17:05:00Z',
    canceled: false,
    positionAt: '2026-12-09T17:04:12Z',
    ...overrides,
  }
}

export function live(trains: Train[], nucleo = '10'): LiveResponse {
  return {
    takenAt: '2026-12-09T17:04:20Z',
    positionsAt: '2026-12-09T17:04:15Z',
    nucleo,
    trains,
  }
}

export const shapes: Shapes = {
  type: 'FeatureCollection',
  features: [
    {
      type: 'Feature',
      id: '10_C5',
      geometry: {
        type: 'LineString',
        coordinates: [
          [-3.8323, 40.2533],
          [-3.6892, 40.4066],
        ],
      },
      properties: {
        nucleo: '10',
        line: 'C5',
        color: '#FECB00',
        textColor: '#FFFFFF',
      },
    },
  ],
}
