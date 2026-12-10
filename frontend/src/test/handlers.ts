import { http, HttpResponse, sse } from 'msw'
import { LIVE_EVENT } from '../api/live'
import {
  alert,
  alerts,
  departure,
  departures,
  live,
  nucleos,
  punctuality,
  shapes,
  stops,
  train,
} from './fixtures'

export const handlers = [
  http.get('/api/nucleos', () => HttpResponse.json(nucleos)),
  http.get('/api/stops', () => HttpResponse.json(stops)),
  http.get('/api/shapes', () => HttpResponse.json(shapes)),
  http.get('/api/stops/:id/departures', ({ params }) =>
    params.id === '18000'
      ? HttpResponse.json(departures([departure()]))
      : HttpResponse.json(
          { title: 'Estación desconocida', status: 404 },
          {
            status: 404,
            headers: { 'Content-Type': 'application/problem+json' },
          },
        ),
  ),
  http.get('/api/alerts', () => HttpResponse.json(alerts([alert()]))),
  http.get('/api/punctuality', () => HttpResponse.json(punctuality())),
  sse('/api/live/stream', ({ client, request }) => {
    const nucleo = new URL(request.url).searchParams.get('nucleo') ?? '10'
    client.send({
      event: LIVE_EVENT,
      data: JSON.stringify(live([train()], nucleo)),
    } as never)
  }),
]
