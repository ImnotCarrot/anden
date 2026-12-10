import { act, renderHook } from '@testing-library/react'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { resetVisibility, setVisibility } from '../test/visibility'
import { HIDDEN_GRACE_MS, usePageVisible } from './usePageVisible'

describe('usePageVisible', () => {
  beforeEach(() => vi.useFakeTimers())
  afterEach(() => {
    vi.useRealTimers()
    resetVisibility()
  })

  it('turns hidden only after the grace period', () => {
    const { result } = renderHook(() => usePageVisible())
    expect(result.current).toBe(true)

    act(() => setVisibility('hidden'))
    act(() => vi.advanceTimersByTime(HIDDEN_GRACE_MS - 1))
    expect(result.current).toBe(true)

    act(() => vi.advanceTimersByTime(1))
    expect(result.current).toBe(false)

    act(() => setVisibility('visible'))
    expect(result.current).toBe(true)
  })

  it('ignores a quick switch to another tab', () => {
    const { result } = renderHook(() => usePageVisible())

    act(() => setVisibility('hidden'))
    act(() => vi.advanceTimersByTime(HIDDEN_GRACE_MS / 2))
    act(() => setVisibility('visible'))
    act(() => vi.advanceTimersByTime(HIDDEN_GRACE_MS))

    expect(result.current).toBe(true)
  })

  it('starts hidden in a background tab', () => {
    setVisibility('hidden', false)

    const { result } = renderHook(() => usePageVisible())

    expect(result.current).toBe(false)
  })
})
