import { screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { http, HttpResponse } from 'msw'
import { describe, expect, it, vi } from 'vitest'
import { punctuality } from '../test/fixtures'
import { renderApp } from '../test/render'
import { server } from '../test/server'

describe('PunctualityPage', () => {
  it('sums up the period', async () => {
    renderApp('/puntualidad')

    expect(await screen.findByRole('status')).toHaveTextContent(
      'Del miércoles, 11 de noviembre al jueves, 10 de diciembre · 2 días con datos',
    )
    const tiles = screen.getAllByRole('definition')
    expect(tiles.map((t) => t.textContent?.replace(/\s/g, ' '))).toEqual([
      '80 %',
      'menos de 1 min de retraso',
      '5 %',
      'de las salidas vistas',
      '45 s',
      'máximo: 10 min',
      '200',
      'de 240 previstas (83 %)',
    ])
  })

  it('ranks the lines and leaves out those seen too little', async () => {
    renderApp('/puntualidad')

    const table = await screen.findByRole('table', {
      name: 'Líneas de la más a la menos puntual',
    })
    const rows = within(table).getAllByRole('row').slice(1)
    expect(rows.map((r) => r.textContent)).toEqual([
      expect.stringMatching(/^C590\s%45 s100$/),
      expect.stringMatching(/^C170\s%45 s100$/),
    ])
    expect(
      screen.getByText(
        'Hay 1 línea con menos de 20 salidas vistas, que no entra en el ranking.',
      ),
    ).toBeVisible()
  })

  it('ranks the stations with a link to their departures', async () => {
    renderApp('/puntualidad')

    const list = await screen.findByRole('list', { name: 'Más puntuales' })
    const links = within(list).getAllByRole('link')
    expect(links.map((l) => l.textContent)).toEqual([
      'Humanes',
      'Madrid-Atocha Cercanías',
    ])
    expect(links[0]).toHaveAttribute('href', '/estaciones/35609')
    // Only two stations: no separate list of the least punctual.
    expect(screen.queryByRole('list', { name: 'Menos puntuales' })).toBeNull()
  })

  it('shows the share on time by weekday and hour, in service order', async () => {
    renderApp('/puntualidad')

    const heatmap = await screen.findByRole('table', {
      name: /por día de la semana y hora/,
    })
    const [head, ...rows] = within(heatmap).getAllByRole('row')
    // 07 before 00: the trains after midnight close the service day.
    expect(
      within(head!)
        .getAllByRole('columnheader')
        .map((h) => h.textContent),
    ).toEqual(['07', '00'])
    expect(rows).toHaveLength(7)
    expect(within(rows[1]!).getByRole('cell', { name: '97' })).toHaveAttribute(
      'title',
      expect.stringMatching(
        /^Martes, de 7:00 a 7:59: 97\s% en hora de 100 salidas vistas$/,
      ),
    )
    expect(within(rows[2]!).getByRole('cell', { name: '40' })).toBeVisible()
  })

  it('also gives the days as a table', async () => {
    renderApp('/puntualidad')

    await userEvent.click(await screen.findByText('Ver como tabla'))

    const table = screen.getByRole('table', { name: 'Puntualidad día a día' })
    const rows = within(table).getAllByRole('row').slice(1)
    expect(rows.map((r) => r.textContent?.replace(/\s/g, ' '))).toEqual([
      '8 dic80 %15 %5 %45 s100 / 120',
      '9 dic80 %15 %5 %45 s100 / —',
    ])
  })

  it('asks for the núcleo and the period in the URL', async () => {
    const asked: string[] = []
    server.use(
      http.get('/api/punctuality', ({ request }) => {
        asked.push(new URL(request.url).search)
        return HttpResponse.json(punctuality())
      }),
    )
    const { router } = renderApp('/puntualidad?nucleo=41')
    await screen.findByRole('status')
    expect(asked).toEqual(['?nucleo=41&days=30'])

    await userEvent.click(screen.getByRole('button', { name: '7 días' }))

    await vi.waitFor(() => expect(asked).toContain('?nucleo=41&days=7'))
    expect(router.state.location.search).toBe('?nucleo=41&dias=7')
    expect(screen.getByRole('button', { name: '7 días' })).toHaveAttribute(
      'aria-pressed',
      'true',
    )
  })

  it('says when there are no days yet', async () => {
    server.use(
      http.get('/api/punctuality', () =>
        HttpResponse.json(punctuality({ aggregatedDays: 0, available: null })),
      ),
    )
    renderApp('/puntualidad')

    expect(await screen.findByRole('status')).toHaveTextContent(
      'Todavía no hay datos de puntualidad.',
    )
    expect(screen.queryByRole('table')).toBeNull()
  })

  it('points to the days with data when the period has none', async () => {
    server.use(
      http.get('/api/punctuality', () =>
        HttpResponse.json(punctuality({ aggregatedDays: 0 })),
      ),
    )
    renderApp('/puntualidad')

    expect(await screen.findByRole('status')).toHaveTextContent(
      'Hay datos del martes, 8 de diciembre al miércoles, 9 de diciembre.',
    )
  })

  it('offers Madrid for an unknown núcleo', async () => {
    const { router } = renderApp('/puntualidad?nucleo=99&dias=7')

    await userEvent.click(
      await screen.findByRole('button', { name: 'Ver Madrid' }),
    )

    expect(router.state.location.search).toBe('?dias=7')
  })

  it('reports errors', async () => {
    server.use(
      http.get(
        '/api/punctuality',
        () => new HttpResponse(null, { status: 500 }),
      ),
    )
    renderApp('/puntualidad')

    expect(await screen.findByRole('alert')).toHaveTextContent(
      'No se ha podido cargar la puntualidad.',
    )
  })
})
