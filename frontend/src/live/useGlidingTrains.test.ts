import { act, renderHook } from '@testing-library/react'
import { afterEach, describe, expect, it, vi } from 'vitest'
import type { Train } from '../api/live'
import { train } from '../test/fixtures'
import { GLIDE_MS } from './motion'
import { useGlidingTrains } from './useGlidingTrains'

describe('useGlidingTrains', () => {
  afterEach(() => {
    vi.useRealTimers()
    vi.unstubAllGlobals()
  })

  const at = (lon: number) => [train({ lon, lat: 40.4 })]

  it('glides to the new position and ends on it', () => {
    vi.useFakeTimers({
      toFake: ['requestAnimationFrame', 'cancelAnimationFrame', 'performance'],
    })
    const { result, rerender } = renderHook(
      ({ trains }: { trains: Train[] }) => useGlidingTrains(trains),
      { initialProps: { trains: at(-3.7) } },
    )

    rerender({ trains: at(-3.68) })
    act(() => vi.advanceTimersByTime(GLIDE_MS / 2))
    const halfway = result.current[0]!.lon
    expect(halfway).toBeGreaterThan(-3.7)
    expect(halfway).toBeLessThan(-3.68)

    act(() => vi.advanceTimersByTime(GLIDE_MS))
    expect(result.current[0]!.lon).toBe(-3.68)
  })

  it('jumps when the system asks for reduced motion', () => {
    vi.stubGlobal('matchMedia', (query: string) => ({
      matches: query === '(prefers-reduced-motion: reduce)',
    }))
    const { result, rerender } = renderHook(
      ({ trains }: { trains: Train[] }) => useGlidingTrains(trains),
      { initialProps: { trains: at(-3.7) } },
    )

    rerender({ trains: at(-3.68) })

    expect(result.current[0]!.lon).toBe(-3.68)
  })
})
