import { useEffect, useRef, useState } from 'react'
import type { Train } from '../api/live'
import {
  easeInOut,
  GLIDE_MS,
  inBetween,
  positionsOf,
  type Position,
} from './motion'

function prefersReducedMotion(): boolean {
  return (
    typeof window.matchMedia === 'function' &&
    window.matchMedia('(prefers-reduced-motion: reduce)').matches
  )
}

/**
 * The trains as they should be drawn now: after each update they glide from
 * where they were drawn to their new position, instead of jumping (GLIDE_MS).
 * With reduced motion in the system settings they jump.
 */
export function useGlidingTrains(trains: Train[]): Train[] {
  const [shown, setShown] = useState(trains)
  // Where each train was last drawn, also halfway through a glide.
  const drawn = useRef<Map<string, Position>>(positionsOf(trains))

  useEffect(() => {
    const from = drawn.current
    const show = (next: Train[]) => {
      drawn.current = positionsOf(next)
      setShown(next)
    }
    if (prefersReducedMotion()) {
      show(trains)
      return
    }
    const start = performance.now()
    let frame = requestAnimationFrame(function step(now) {
      const t = easeInOut((now - start) / GLIDE_MS)
      show(inBetween(from, trains, t))
      if (t < 1) frame = requestAnimationFrame(step)
    })
    return () => cancelAnimationFrame(frame)
  }, [trains])

  return shown
}
