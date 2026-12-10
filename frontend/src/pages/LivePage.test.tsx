import { screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { sse } from 'msw'
import { describe, expect, it, vi } from 'vitest'
import { LIVE_EVENT } from '../api/live'
import { live, train } from '../test/fixtures'
import { renderApp } from '../test/render'
import { server } from '../test/server'

vi.mock('../components/TrainMap', () => import('../test/TrainMapStub'))

describe('LivePage', () => {
  it('shows the trains of Madrid by default', async () => {
    renderApp('/')

    expect(screen.getByRole('status')).toHaveTextContent('Conectando…')
    expect(
      await screen.findByRole('button', { name: 'C5-23731-PLATF.(5)' }),
    ).toBeVisible()
    expect(screen.getByRole('status')).toHaveTextContent(
      '1 tren · posiciones de las 18:04:15',
    )
    expect(screen.getByRole('combobox', { name: 'Núcleo' })).toHaveValue('10')
  })

  it('frames the map on the stations of the núcleo', async () => {
    renderApp('/')

    const map = await screen.findByTestId('map')
    await vi.waitFor(() =>
      expect(map.dataset.bounds).toBe('[[-3.8323,40.2533],[-3.6892,40.4066]]'),
    )
  })

  it('draws the lines of the núcleo', async () => {
    renderApp('/')

    const map = await screen.findByTestId('map')
    await vi.waitFor(() => expect(map.dataset.lines).toBe('C5'))
  })

  it('opens the panel of the clicked train and keeps it in the URL', async () => {
    const { router } = renderApp('/')

    await userEvent.click(
      await screen.findByRole('button', { name: 'C5-23731-PLATF.(5)' }),
    )

    const panel = screen.getByRole('complementary', {
      name: 'Tren seleccionado',
    })
    expect(panel).toHaveTextContent('C5a Humanes')
    expect(panel).toHaveTextContent('Parado enMadrid-Atocha Cercanías')
    expect(panel).toHaveTextContent('Hora prevista18:02')
    expect(panel).toHaveTextContent('Hora estimada18:05')
    expect(panel).toHaveTextContent('Retraso3 min tarde')
    expect(router.state.location.search).toBe('?tren=1040L23731C5')

    await userEvent.click(within(panel).getByRole('button', { name: 'Cerrar' }))
    expect(screen.queryByRole('complementary')).not.toBeInTheDocument()
  })

  it('switches núcleo and listens to its stream', async () => {
    server.use(
      sse('/api/live/stream', ({ client, request }) => {
        const nucleo = new URL(request.url).searchParams.get('nucleo')
        const label = nucleo === '41' ? 'C1-35004' : 'C5-23731'
        client.send({
          event: LIVE_EVENT,
          data: JSON.stringify(live([train({ vehicle: { id: 'x', label } })])),
        } as never)
      }),
    )
    const { router } = renderApp('/?nucleo=10&tren=1040L23731C5')
    await screen.findByRole('button', { name: 'C5-23731' })

    await userEvent.selectOptions(
      screen.getByRole('combobox', { name: 'Núcleo' }),
      'Murcia/Alicante',
    )

    expect(
      await screen.findByRole('button', { name: 'C1-35004' }),
    ).toBeVisible()
    expect(
      screen.queryByRole('button', { name: 'C5-23731' }),
    ).not.toBeInTheDocument()
    expect(router.state.location.search).toBe('?nucleo=41')
  })

  it('says when the selected train is no longer in service', async () => {
    renderApp('/?tren=gone')

    await screen.findByRole('button', { name: 'C5-23731-PLATF.(5)' })
    expect(screen.getByRole('complementary')).toHaveTextContent(
      'Este tren ya no aparece en los datos de Renfe.',
    )
  })

  it('rejects an unknown núcleo', async () => {
    const { router } = renderApp('/?nucleo=99')

    expect(await screen.findByRole('alert')).toHaveTextContent(
      'No existe el núcleo «99»',
    )
    await userEvent.click(screen.getByRole('button', { name: 'Ver Madrid' }))
    expect(router.state.location.search).toBe('')
  })

  it('opens the legend on demand', async () => {
    renderApp('/')
    const toggle = await screen.findByRole('button', { name: 'Leyenda' })
    expect(toggle).toHaveAttribute('aria-expanded', 'false')

    await userEvent.click(toggle)

    expect(toggle).toHaveAttribute('aria-expanded', 'true')
    expect(screen.getByRole('list', { name: 'Leyenda' })).toHaveTextContent(
      'Sin datos de retraso',
    )
  })
})
