import { useQuery } from '@tanstack/react-query'
import { lazy, Suspense } from 'react'
import { useSearchParams } from 'react-router'
import type { LiveResponse } from '../api/live'
import { nucleosQuery } from '../api/nucleos'
import { shapesQuery } from '../api/shapes'
import { stopsQuery } from '../api/stops'
import { DelayLegend } from '../components/DelayLegend'
import { NucleoSelect } from '../components/NucleoSelect'
import { TrainPanel } from '../components/TrainPanel'
import { boundsOf } from '../live/geo'
import { formatTime } from '../live/time'
import { useLiveTrains, type LiveConnection } from '../live/useLiveTrains'

const TrainMap = lazy(() => import('../components/TrainMap'))

/** Madrid: the núcleo with most trains. */
export const DEFAULT_NUCLEO = '10'

export function LivePage() {
  const [params, setParams] = useSearchParams()
  const nucleo = params.get('nucleo') ?? DEFAULT_NUCLEO
  const selected = params.get('tren')

  const nucleos = useQuery(nucleosQuery)
  const stops = useQuery(stopsQuery(nucleo))
  const shapes = useQuery(shapesQuery(nucleo))
  const { live, connection } = useLiveTrains(nucleo)
  const trains = live?.trains ?? []

  const update = (changes: Record<string, string | null>) =>
    setParams((current) => {
      const next = new URLSearchParams(current)
      for (const [key, value] of Object.entries(changes)) {
        if (value === null) next.delete(key)
        else next.set(key, value)
      }
      return next
    })

  if (nucleos.data && !nucleos.data.some((n) => n.id === nucleo)) {
    return (
      <p role="alert">
        No existe el núcleo «{nucleo}».{' '}
        <button
          type="button"
          className="underline"
          onClick={() => update({ nucleo: null, tren: null })}
        >
          Ver Madrid
        </button>
      </p>
    )
  }

  return (
    <section className="flex flex-col gap-3">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <h1 className="sr-only">Trenes en circulación</h1>
        <NucleoSelect
          nucleos={nucleos.data ?? []}
          value={nucleo}
          onChange={(id) => update({ nucleo: id, tren: null })}
        />
        <LiveStatus connection={connection} live={live} />
      </div>
      <DelayLegend />
      <div className="relative h-[70vh] min-h-96 overflow-hidden rounded border border-slate-200 bg-slate-100">
        <Suspense
          fallback={<p className="p-4 text-slate-600">Cargando el mapa…</p>}
        >
          <TrainMap
            trains={trains}
            shapes={shapes.data ?? null}
            bounds={stops.data ? boundsOf(stops.data) : null}
            selected={selected}
            onSelect={(tripId) => update({ tren: tripId })}
          />
        </Suspense>
        {selected && (
          <div className="absolute top-3 left-3 w-72 max-w-[calc(100%-1.5rem)]">
            <TrainPanel
              train={trains.find((t) => t.tripId === selected)}
              onClose={() => update({ tren: null })}
            />
          </div>
        )}
      </div>
    </section>
  )
}

function LiveStatus({
  connection,
  live,
}: {
  connection: LiveConnection
  live: LiveResponse | null
}) {
  const at = formatTime(live?.positionsAt ?? null, true)
  const text = {
    connecting: 'Conectando…',
    open: `${count(live?.trains.length ?? 0)} · posiciones de las ${at}`,
    reconnecting: `Reconectando… (datos de las ${at})`,
    closed: 'Sin conexión con el servidor',
  }[connection]
  return (
    <p role="status" className="text-sm text-slate-600">
      {text}
    </p>
  )
}

function count(trains: number): string {
  return trains === 1 ? '1 tren' : `${trains} trenes`
}
