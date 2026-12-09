import { screen, within } from '@testing-library/react'
import { http, HttpResponse } from 'msw'
import { describe, expect, it } from 'vitest'
import { alert, alerts, departure, departures } from '../test/fixtures'
import { renderApp } from '../test/render'
import { server } from '../test/server'

function rows() {
  return within(screen.getByRole('table', { name: 'Próximas salidas' }))
    .getAllByRole('row')
    .slice(1)
}

describe('StationPage', () => {
  it('shows the next departures with their delay', async () => {
    server.use(
      http.get('/api/stops/:id/departures', () =>
        HttpResponse.json(
          departures([
            departure(),
            departure({
              tripId: 'on-time',
              destination: 'Móstoles-El Soto',
              scheduledAt: '2026-12-09T17:10:00Z',
              expectedAt: '2026-12-09T17:10:30Z',
              delay: 30,
            }),
            departure({
              tripId: 'not-yet',
              scheduledAt: '2026-12-09T17:20:00Z',
              expectedAt: '2026-12-09T17:20:00Z',
              delay: null,
              realtime: false,
            }),
            departure({
              tripId: 'canceled',
              scheduledAt: '2026-12-09T17:25:00Z',
              expectedAt: '2026-12-09T17:25:00Z',
              delay: null,
              canceled: true,
            }),
          ]),
        ),
      ),
    )
    renderApp('/estaciones/18000')

    expect(
      await screen.findByRole('heading', { name: 'Madrid-Atocha Cercanías' }),
    ).toBeVisible()
    expect(screen.getByRole('status')).toHaveTextContent(
      'Actualizado a las 18:04:20',
    )
    const [late, onTime, unknown, canceled] = rows()
    expect(late).toHaveTextContent(
      '18:05prevista a las 18:02C5Humanes3 min tarde',
    )
    expect(onTime).toHaveTextContent('18:10C5Móstoles-El SotoEn hora')
    expect(unknown).toHaveTextContent('18:20C5HumanesSin datos')
    expect(canceled).toHaveTextContent('18:25C5HumanesCancelado')
  })

  it('shows an early train at its expected time', async () => {
    server.use(
      http.get('/api/stops/:id/departures', () =>
        HttpResponse.json(
          departures([
            departure({ delay: -120, expectedAt: '2026-12-09T17:00:00Z' }),
          ]),
        ),
      ),
    )
    renderApp('/estaciones/18000')

    await screen.findByRole('table')
    expect(rows()[0]).toHaveTextContent(
      '18:00prevista a las 18:02C5Humanes2 min antes',
    )
  })

  it('shows the notices that affect the station', async () => {
    renderApp('/estaciones/18000')

    const notices = await screen.findByRole('region', { name: 'Incidencias' })
    expect(notices).toHaveTextContent(
      'Por obras entre Atocha y Villaverde Bajo',
    )
  })

  it('hides the notices section when there are none', async () => {
    server.use(http.get('/api/alerts', () => HttpResponse.json(alerts([]))))
    renderApp('/estaciones/18000')

    await screen.findByRole('table')
    expect(
      screen.queryByRole('region', { name: 'Incidencias' }),
    ).not.toBeInTheDocument()
  })

  it('says when no train leaves soon', async () => {
    server.use(
      http.get('/api/stops/:id/departures', () =>
        HttpResponse.json(departures([])),
      ),
    )
    renderApp('/estaciones/18000')

    expect(
      await screen.findByText('No hay salidas en las próximas 3 horas.'),
    ).toBeVisible()
  })

  it('asks for the notices of the station only', async () => {
    let asked: string | null = null
    server.use(
      http.get('/api/alerts', ({ request }) => {
        asked = new URL(request.url).search
        return HttpResponse.json(alerts([alert()]))
      }),
    )
    renderApp('/estaciones/18000')

    await screen.findByRole('region', { name: 'Incidencias' })
    expect(asked).toBe('?stop=18000')
  })

  it('rejects an unknown station', async () => {
    renderApp('/estaciones/nope')

    expect(
      await screen.findByRole('heading', { name: 'Estación desconocida' }),
    ).toBeVisible()
    expect(
      screen.getByRole('link', { name: 'Buscar una estación' }),
    ).toHaveAttribute('href', '/estaciones')
  })
})
