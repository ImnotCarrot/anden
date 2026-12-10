import { useEffect, useState } from 'react'

export const HIDDEN_GRACE_MS = 60_000

function isVisible(): boolean {
  return document.visibilityState !== 'hidden'
}

/** False once the page has been hidden for `graceMs`, true again when shown. */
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
