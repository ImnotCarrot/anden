import { http, HttpResponse } from 'msw'
import { describe, expect, it } from 'vitest'
import { server } from '../test/server'
import { ApiError, getJson } from './client'
import { createQueryClient } from './queryClient'

describe('getJson', () => {
  it('turns a Problem Details body into an ApiError', async () => {
    server.use(
      http.get('/api/stops/x/departures', () =>
        HttpResponse.json(
          { title: 'Not Found', detail: 'Estación desconocida', status: 404 },
          { status: 404 },
        ),
      ),
    )

    const error = await getJson('/api/stops/x/departures').catch((e) => e)

    expect(error).toBeInstanceOf(ApiError)
    expect(error).toMatchObject({
      status: 404,
      message: 'Estación desconocida',
    })
  })

  it('falls back to the status when the body is not JSON', async () => {
    server.use(
      http.get(
        '/api/nucleos',
        () => new HttpResponse('Bad gateway', { status: 502 }),
      ),
    )

    await expect(getJson('/api/nucleos')).rejects.toThrow('HTTP 502')
  })
})

describe('createQueryClient', () => {
  const retry = createQueryClient().getDefaultOptions().queries?.retry as (
    failures: number,
    error: Error,
  ) => boolean

  it('does not retry client errors', () => {
    expect(retry(0, new ApiError(404))).toBe(false)
  })

  it('retries server and network errors twice', () => {
    expect(retry(0, new ApiError(503))).toBe(true)
    expect(retry(1, new TypeError('Failed to fetch'))).toBe(true)
    expect(retry(2, new ApiError(503))).toBe(false)
  })
})
