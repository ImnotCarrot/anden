import { useEffect, useState } from 'react'

/** How long a page can stay in the background before it counts as hidden. */
export const HIDDEN_GRACE_MS = 60_000

function isVisible(): boolean {
  return document.visibilityState !== 'hidden'
}

/**
 * Whether the page is being looked at. It turns false only after the page has
 * been hidden for `graceMs` (a quick switch to another tab changes nothing)
 * and true again as soon as it is shown.
 */
export function usePageVisible(graceMs = HIDDEN_GRACE_MS): boolean {
  const [visible, setVisible] = useState(isVisible)

  useEffect(() => {
    let timer: ReturnType<typeof setTimeout> | undefined
    const onChange = () => {
      clearTimeout(timer)
      if (isVisible()) {
        setVisible(true)
      } else {
        timer = setTimeout(() => setVisible(false), graceMs)
      }
    }
    document.addEventListener('visibilitychange', onChange)
    return () => {
      clearTimeout(timer)
      document.removeEventListener('visibilitychange', onChange)
    }
  }, [graceMs])

  return visible
}
