import { screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { http, HttpResponse } from 'msw'
import { describe, expect, it } from 'vitest'
import { server } from '../test/server'
import { renderApp } from '../test/render'

describe('HomePage', () => {
  it('lists the nucleos with their lines and stations', async () => {
    renderApp('/')

    expect(screen.getByText('Cargando…')).toBeInTheDocument()
    expect(await screen.findByText('Madrid')).toBeInTheDocument()
    expect(screen.getByText('12 líneas · 96 estaciones')).toBeInTheDocument()
    expect(screen.getByText('Murcia/Alicante')).toBeInTheDocument()
  })

  it('shows the problem detail and retries on demand', async () => {
    server.use(
      http.get('/api/nucleos', () =>
        HttpResponse.json(
          { title: 'Service Unavailable', detail: 'Sin horarios', status: 503 },
          {
            status: 503,
            headers: { 'Content-Type': 'application/problem+json' },
          },
        ),
      ),
    )
    renderApp('/')

    expect(await screen.findByRole('alert')).toHaveTextContent('Sin horarios')

    server.resetHandlers()
    await userEvent.click(screen.getByRole('button', { name: 'Reintentar' }))
    expect(await screen.findByText('Madrid')).toBeInTheDocument()
  })
})
