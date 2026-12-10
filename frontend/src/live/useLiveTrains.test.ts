import { act, renderHook, waitFor } from '@testing-library/react'
import { http, HttpResponse, sse } from 'msw'
import { afterEach, describe, expect, it, vi } from 'vitest'
import { LIVE_EVENT } from '../api/live'
import { live, train } from '../test/fixtures'
import { server } from '../test/server'
import { resetVisibility, setVisibility } from '../test/visibility'
import { useLiveTrains } from './useLiveTrains'
import { HIDDEN_GRACE_MS } from './usePageVisible'

describe('useLiveTrains', () => {
  afterEach(() => {
    vi.useRealTimers()
    resetVisibility()
  })

  it('receives every snapshot of the stream', async () => {
    server.use(
      sse('/api/live/stream', ({ client }) => {
        client.send({
          event: LIVE_EVENT,
          data: JSON.stringify(live([train()])),
        } as never)
        setTimeout(
          () =>
            client.send({
              event: LIVE_EVENT,
              data: JSON.stringify(live([train(), train({ tripId: 'b' })])),
            } as never),
          20,
        )
      }),
    )
    const { result } = renderHook(() => useLiveTrains('10'))

    expect(result.current.connection).toBe('connecting')
    await waitFor(() => expect(result.current.live?.trains).toHaveLength(2))
    expect(result.current.connection).toBe('open')
  })

  it('keeps the last data while the browser reconnects', async () => {
    server.use(
      sse('/api/live/stream', ({ client }) => {
        client.send({
          event: LIVE_EVENT,
          data: JSON.stringify(live([train()])),
        } as never)
        setTimeout(() => client.error(), 20)
      }),
    )
    const { result } = renderHook(() => useLiveTrains('10'))

    await waitFor(() => expect(result.current.connection).toBe('reconnecting'))
    expect(result.current.live?.trains).toHaveLength(1)
  })

  it('gives up when the server refuses the stream', async () => {
    server.use(
      http.get('/api/live/stream', () =>
        HttpResponse.json({ detail: 'Núcleo desconocido' }, { status: 404 }),
      ),
    )
    const { result } = renderHook(() => useLiveTrains('99'))

    await waitFor(() => expect(result.current.connection).toBe('closed'))
    expect(result.current.live).toBeNull()
  })

  it('drops the old núcleo while the new one connects', async () => {
    const { result, rerender } = renderHook(
      ({ nucleo }) => useLiveTrains(nucleo),
      {
        initialProps: { nucleo: '10' },
      },
    )
    await waitFor(() => expect(result.current.connection).toBe('open'))

    server.use(sse('/api/live/stream', () => {}))
    rerender({ nucleo: '41' })

    expect(result.current).toEqual({ live: null, connection: 'connecting' })
  })

  it('does not connect from a background tab until it is shown', async () => {
    let streams = 0
    server.use(
      sse('/api/live/stream', ({ client }) => {
        streams++
        client.send({
          event: LIVE_EVENT,
          data: JSON.stringify(live([train()])),
        } as never)
      }),
    )
    setVisibility('hidden', false)
    const { result } = renderHook(() => useLiveTrains('10'))
    expect(streams).toBe(0)

    act(() => setVisibility('visible'))

    await waitFor(() => expect(result.current.connection).toBe('open'))
    expect(streams).toBe(1)
  })

  it('closes the stream when the page stays hidden and keeps the data', async () => {
    vi.useFakeTimers({ shouldAdvanceTime: true })
    const close = vi.spyOn(EventSource.prototype, 'close')
    const { result } = renderHook(() => useLiveTrains('10'))
    await waitFor(() => expect(result.current.connection).toBe('open'))

    act(() => setVisibility('hidden'))
    act(() => vi.advanceTimersByTime(HIDDEN_GRACE_MS))

    expect(close).toHaveBeenCalledOnce()
    expect(result.current.live?.trains).toHaveLength(1)
    close.mockRestore()
  })
})
