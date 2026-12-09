import { describe, expect, it } from 'vitest'
import { delayLevel, formatDelay } from './delay'

describe('delayLevel', () => {
  it.each([
    [null, 'unknown'],
    [-120, 'on_time'],
    [0, 'on_time'],
    [59, 'on_time'],
    [60, 'late'],
    [299, 'late'],
    [300, 'very_late'],
  ] as const)('%s s is %s', (delay, level) => {
    expect(delayLevel({ delay, canceled: false })).toBe(level)
  })

  it('puts cancelation before any delay', () => {
    expect(delayLevel({ delay: 600, canceled: true })).toBe('canceled')
  })
})

describe('formatDelay', () => {
  it.each([
    [null, 'Sin datos'],
    [0, 'En hora'],
    [59, 'En hora'],
    [-59, 'En hora'],
    [180, '3 min tarde'],
    [-120, '2 min antes'],
  ] as const)('%s s reads "%s"', (delay, text) => {
    expect(formatDelay(delay)).toBe(text)
  })
})
