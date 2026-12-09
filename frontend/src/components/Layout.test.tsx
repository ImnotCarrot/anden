import { screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it } from 'vitest'
import { renderApp } from '../test/render'

describe('Layout', () => {
  it('credits Renfe as the data source on every page', () => {
    renderApp('/acerca')

    expect(screen.getByRole('contentinfo')).toHaveTextContent(
      'Origen de los datos: Renfe Operadora',
    )
  })

  it('navigates between pages', async () => {
    const { router } = renderApp('/')

    await userEvent.click(screen.getByRole('link', { name: 'Acerca de' }))

    expect(router.state.location.pathname).toBe('/acerca')
    expect(
      screen.getByRole('heading', { name: 'Acerca de anden' }),
    ).toBeInTheDocument()
  })

  it('shows a not found page for unknown paths', () => {
    renderApp('/no-existe')

    expect(
      screen.getByRole('heading', { name: 'Página no encontrada' }),
    ).toBeInTheDocument()
  })
})
