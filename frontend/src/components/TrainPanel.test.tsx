import { render, screen } from '@testing-library/react'
import { MemoryRouter } from 'react-router'
import { describe, expect, it } from 'vitest'
import { train } from '../test/fixtures'
import { TrainPanel } from './TrainPanel'

describe('TrainPanel', () => {
  it('links to the departures of the stop', () => {
    render(<TrainPanel train={train()} onClose={() => {}} />, {
      wrapper: MemoryRouter,
    })

    expect(
      screen.getByRole('link', { name: 'Madrid-Atocha Cercanías' }),
    ).toHaveAttribute('href', '/estaciones/18000')
  })

  it('says when the train has left the stop', () => {
    render(
      <TrainPanel train={train({ status: 'departed' })} onClose={() => {}} />,
      {
        wrapper: MemoryRouter,
      },
    )

    expect(screen.getByRole('complementary')).toHaveTextContent(
      'Ha salido deMadrid-Atocha Cercanías',
    )
  })

  it('shows a canceled train without times', () => {
    render(
      <TrainPanel train={train({ canceled: true })} onClose={() => {}} />,
      { wrapper: MemoryRouter },
    )

    expect(screen.getByRole('complementary')).toHaveTextContent(
      'EstadoCancelado',
    )
    expect(screen.queryByText('Hora estimada')).not.toBeInTheDocument()
  })

  it('copes with a train missing from the schedule', () => {
    render(
      <TrainPanel
        train={train({
          line: null,
          destination: null,
          stop: null,
          delay: null,
        })}
        onClose={() => {}}
      />,
      { wrapper: MemoryRouter },
    )

    const panel = screen.getByRole('complementary')
    expect(panel).toHaveTextContent('Línea desconocidaDestino desconocido')
    expect(panel).toHaveTextContent('RetrasoSin datos')
    expect(panel).not.toHaveTextContent('Parado en')
  })
})
