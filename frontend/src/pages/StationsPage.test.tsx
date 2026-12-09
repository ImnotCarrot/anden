import { screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it } from 'vitest'
import { renderApp } from '../test/render'

describe('StationsPage', () => {
  it('lists the stations of Madrid in alphabetical order', async () => {
    renderApp('/estaciones')

    const list = await screen.findByRole('list', { name: 'Estaciones' })
    expect(
      within(list)
        .getAllByRole('link')
        .map((link) => link.textContent),
    ).toEqual(['Humanes', 'Madrid-Atocha Cercanías'])
  })

  it('finds a station ignoring accents and case', async () => {
    renderApp('/estaciones')
    await screen.findByRole('list', { name: 'Estaciones' })

    await userEvent.type(
      screen.getByRole('searchbox', { name: 'Buscar estación' }),
      'CERCANIAS',
    )

    expect(
      within(screen.getByRole('list', { name: 'Estaciones' })).getAllByRole(
        'link',
      ),
    ).toHaveLength(1)
  })

  it('says when no station matches', async () => {
    renderApp('/estaciones')
    await screen.findByRole('list', { name: 'Estaciones' })

    await userEvent.type(
      screen.getByRole('searchbox', { name: 'Buscar estación' }),
      'Sol',
    )

    expect(screen.getByText('Ninguna estación coincide.')).toBeVisible()
  })

  it('opens the departures of a station', async () => {
    const { router } = renderApp('/estaciones')

    await userEvent.click(
      await screen.findByRole('link', { name: 'Madrid-Atocha Cercanías' }),
    )

    expect(router.state.location.pathname).toBe('/estaciones/18000')
    expect(
      await screen.findByRole('table', { name: 'Próximas salidas' }),
    ).toBeVisible()
  })

  it('keeps the núcleo in the URL', async () => {
    const { router } = renderApp('/estaciones')
    await screen.findByRole('option', { name: 'Murcia/Alicante' })

    await userEvent.selectOptions(
      screen.getByRole('combobox', { name: 'Núcleo' }),
      'Murcia/Alicante',
    )

    expect(router.state.location.search).toBe('?nucleo=41')
  })

  it('rejects an unknown núcleo', async () => {
    renderApp('/estaciones?nucleo=99')

    expect(await screen.findByRole('alert')).toHaveTextContent(
      'No existe el núcleo «99»',
    )
  })
})
