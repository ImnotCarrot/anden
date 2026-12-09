import { describe, expect, it } from 'vitest'
import { stops } from '../test/fixtures'
import { matching } from './stations'

describe('matching', () => {
  it('ignores accents, case and surrounding spaces', () => {
    expect(matching(stops, '  cercanias ').map((s) => s.id)).toEqual(['18000'])
    expect(matching(stops, 'ATOCHA').map((s) => s.id)).toEqual(['18000'])
  })

  it('returns every station, sorted, for an empty search', () => {
    expect(matching(stops, '').map((s) => s.name)).toEqual([
      'Humanes',
      'Madrid-Atocha Cercanías',
    ])
  })
})
