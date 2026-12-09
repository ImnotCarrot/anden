import { render, screen } from '@testing-library/react'
import { describe, expect, it } from 'vitest'
import { train } from '../test/fixtures'
import { TrainPanel } from './TrainPanel'

describe('TrainPanel', () => {
  it('shows a canceled train without times', () => {
    render(<TrainPanel train={train({ canceled: true })} onClose={() => {}} />)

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
    )

    const panel = screen.getByRole('complementary')
    expect(panel).toHaveTextContent('Línea desconocidaDestino desconocido')
    expect(panel).toHaveTextContent('RetrasoSin datos')
    expect(panel).not.toHaveTextContent('Parado en')
  })
})
