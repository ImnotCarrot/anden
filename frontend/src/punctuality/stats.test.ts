import { describe, expect, it } from 'vitest'
import { stats } from '../test/fixtures'
import {
  coverage,
  formatDay,
  formatSeconds,
  formatShare,
  onTimeShare,
  rank,
} from './stats'

describe('punctuality stats', () => {
  it('ranks by share on time, then mean delay, leaving out the few seen', () => {
    const groups = [
      { id: 'a', stats: stats({ onTime: 70 }) },
      { id: 'b', stats: stats({ onTime: 90, meanDelay: 50 }) },
      { id: 'c', stats: stats({ onTime: 90, meanDelay: 20 }) },
      { id: 'd', stats: stats({ observed: 19, onTime: 19 }) },
    ]

    expect(rank(groups).map((g) => g.id)).toEqual(['c', 'b', 'a'])
  })

  it('has no share without departures seen', () => {
    expect(onTimeShare(stats({ observed: 0, onTime: 0 }))).toBeNull()
    expect(onTimeShare(stats())).toBe(0.8)
    expect(coverage(stats({ scheduled: null }))).toBeNull()
    expect(coverage(stats({ scheduled: 0 }))).toBeNull()
    expect(coverage(stats({ scheduled: 50 }))).toBe(1)
  })

  it('formats shares, delays and days in Spanish', () => {
    expect(formatShare(0.825)).toMatch(/^83\s%$/)
    expect(formatShare(null)).toBe('—')
    expect(formatSeconds(45)).toBe('45 s')
    expect(formatSeconds(120)).toBe('2 min')
    expect(formatSeconds(130.4)).toBe('2 min 10 s')
    expect(formatSeconds(-30)).toBe('-30 s')
    expect(formatSeconds(null)).toBe('—')
    expect(formatDay('2026-12-09')).toBe('9 dic')
  })
})
