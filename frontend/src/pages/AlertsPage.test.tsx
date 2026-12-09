import { screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { http, HttpResponse } from 'msw'
import { describe, expect, it, vi } from 'vitest'
import { alert, alerts } from '../test/fixtures'
import { renderApp } from '../test/render'
import { server } from '../test/server'

describe('AlertsPage', () => {
  it('lists the notices of the núcleo as Renfe gives them', async () => {
    server.use(
      http.get('/api/alerts', () =>
        HttpResponse.json(
          alerts([
            alert(),
            alert({
              id: 'AVISO_525563',
              activeSince: null,
              description:
                'Igogailua ez dago erabilgarri. // Ascensor fuera de servicio.',
              lines: [],
              stops: [
                {
                  id: '18000',
                  name: 'Madrid-Atocha Cercanías',
                  nucleos: ['10'],
                },
                { id: '99999', name: null, nucleos: ['10'] },
              ],
            }),
          ]),
        ),
      ),
    )
    renderApp('/incidencias')

    const [lineNotice, stopNotice] = await screen.findAllByRole('article')
    expect(screen.getByRole('status')).toHaveTextContent(
      '2 avisos · publicados por Renfe a las 18:04:10',
    )
    expect(
      within(lineNotice!).getByRole('list', { name: 'Líneas afectadas' }),
    ).toHaveTextContent('C5')
    expect(lineNotice).toHaveTextContent('#MadC5')
    expect(lineNotice).toHaveTextContent('Desde el 9 dic, 06:00')
    expect(stopNotice).toHaveTextContent(
      'Igogailua ez dago erabilgarri. // Ascensor fuera de servicio.',
    )
    expect(
      within(stopNotice!).getByRole('link', {
        name: 'Madrid-Atocha Cercanías',
      }),
    ).toHaveAttribute('href', '/estaciones/18000')
    expect(stopNotice).toHaveTextContent('Estación 99999')
    expect(stopNotice).not.toHaveTextContent('Desde el')
  })

  it('asks for the núcleo in the URL', async () => {
    let asked: string | null = null
    server.use(
      http.get('/api/alerts', ({ request }) => {
        asked = new URL(request.url).search
        return HttpResponse.json(alerts([]))
      }),
    )
    renderApp('/incidencias')
    await screen.findByText('No hay incidencias en este núcleo.')
    await screen.findByRole('option', { name: 'Murcia/Alicante' })
    expect(asked).toBe('?nucleo=10')

    await userEvent.selectOptions(
      screen.getByRole('combobox', { name: 'Núcleo' }),
      'Murcia/Alicante',
    )

    await vi.waitFor(() => expect(asked).toBe('?nucleo=41'))
  })

  it('says when there are no notices', async () => {
    server.use(http.get('/api/alerts', () => HttpResponse.json(alerts([]))))
    renderApp('/incidencias')

    expect(
      await screen.findByText('No hay incidencias en este núcleo.'),
    ).toBeVisible()
    expect(screen.getByRole('status')).toHaveTextContent('0 avisos')
  })
})
