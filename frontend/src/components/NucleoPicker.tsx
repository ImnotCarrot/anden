import { useQuery } from '@tanstack/react-query'
import type { ReactNode } from 'react'
import { nucleosQuery } from '../api/nucleos'
import { useNucleoParam } from '../live/nucleo'
import { NucleoSelect } from './NucleoSelect'

/**
 * Núcleo selector for pages that only depend on the núcleo. Renders the page
 * when the núcleo exists, and a way back to Madrid when it does not.
 */
export function NucleoPicker({
  children,
}: {
  children: (nucleo: string) => ReactNode
}) {
  const [nucleo, setNucleo] = useNucleoParam()
  const nucleos = useQuery(nucleosQuery)

  if (nucleos.data && !nucleos.data.some((n) => n.id === nucleo)) {
    return (
      <p role="alert">
        No existe el núcleo «{nucleo}».{' '}
        <button
          type="button"
          className="underline"
          onClick={() => setNucleo(null)}
        >
          Ver Madrid
        </button>
      </p>
    )
  }
  return (
    <>
      <NucleoSelect
        nucleos={nucleos.data ?? []}
        value={nucleo}
        onChange={setNucleo}
      />
      {children(nucleo)}
    </>
  )
}
