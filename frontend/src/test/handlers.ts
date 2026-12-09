import { http, HttpResponse, sse } from 'msw'
import { LIVE_EVENT } from '../api/live'
import { live, nucleos, shapes, stops, train } from './fixtures'

export const handlers = [
  http.get('/api/nucleos', () => HttpResponse.json(nucleos)),
  http.get('/api/stops', () => HttpResponse.json(stops)),
  http.get('/api/shapes', () => HttpResponse.json(shapes)),
  sse('/api/live/stream', ({ client, request }) => {
    const nucleo = new URL(request.url).searchParams.get('nucleo') ?? '10'
    client.send({
      event: LIVE_EVENT,
      data: JSON.stringify(live([train()], nucleo)),
    } as never)
  }),
]
