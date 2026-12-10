import { useEffect, useState } from 'react'
import { LIVE_EVENT, liveStreamUrl, type LiveResponse } from '../api/live'
import { usePageVisible } from './usePageVisible'

/**
 * connecting: waiting for the first snapshot; open: receiving them;
 * reconnecting: the browser lost the stream and is retrying (it keeps the
 * last data); closed: the server refused it and there will be no more.
 */
export type LiveConnection = 'connecting' | 'open' | 'reconnecting' | 'closed'

interface State {
  nucleo: string
  live: LiveResponse | null
  connection: LiveConnection
}

/**
 * Trains of a núcleo, kept up to date over Server-Sent Events (D-016). The
 * stream is closed while the page is in the background, keeping the last data,
 * and opened again when it comes back: the server starts every stream with the
 * current state (D-034).
 */
export function useLiveTrains(nucleo: string): Omit<State, 'nucleo'> {
  const visible = usePageVisible()
  const [state, setState] = useState<State>({
    nucleo,
    live: null,
    connection: 'connecting',
  })

  useEffect(() => {
    if (!visible) {
      return
    }
    const source = new EventSource(liveStreamUrl(nucleo))
    source.addEventListener(LIVE_EVENT, (event) => {
      const live = JSON.parse(
        (event as MessageEvent<string>).data,
      ) as LiveResponse
      setState({ nucleo, live, connection: 'open' })
    })
    source.addEventListener('error', () => {
      const connection =
        source.readyState === EventSource.CLOSED ? 'closed' : 'reconnecting'
      setState((current) =>
        current.nucleo === nucleo
          ? { ...current, connection }
          : { nucleo, live: null, connection },
      )
    })
    return () => source.close()
  }, [nucleo, visible])

  // Until the new núcleo's first snapshot arrives, do not show the old one.
  if (state.nucleo !== nucleo) {
    return { live: null, connection: 'connecting' }
  }
  return { live: state.live, connection: state.connection }
}
