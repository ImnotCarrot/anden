import { useQuery } from '@tanstack/react-query'
import { lazy, Suspense, useState } from 'react'
import { useSearchParams } from 'react-router'
import type { LiveResponse } from '../api/live'
import { nucleosQuery } from '../api/nucleos'
import { shapesQuery } from '../api/shapes'
import { stopsQuery } from '../api/stops'
import { DelayLegend } from '../components/DelayLegend'
import { NucleoSelect } from '../components/NucleoSelect'
import { TrainPanel } from '../components/TrainPanel'
import { boundsOf } from '../live/geo'
import { DEFAULT_NUCLEO } from '../live/nucleo'
import { formatTime } from '../live/time'
import { useLiveTrains, type LiveConnection } from '../live/useLiveTrains'

const TrainMap = lazy(() => import('../components/TrainMap'))

export function LivePage() {
  const [params, setParams] = useSearchParams()
  const nucleo = params.get('nucleo') ?? DEFAULT_NUCLEO
  const selected = params.get('tren')
  // On a phone the legend takes room from the map: it opens on demand.
  const [legendOpen, setLegendOpen] = useState(false)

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
    <section className="relative -mx-4 -my-6 sm:mx-0 sm:my-0">
      <h1 className="sr-only">Trenes en circulación</h1>
      <div className="relative h-[calc(100dvh-7.5rem)] min-h-[26rem] overflow-hidden bg-slate-200 sm:h-[calc(100dvh-11rem)] sm:rounded-2xl sm:shadow-sm sm:ring-1 sm:ring-slate-900/10">
        <Suspense
          fallback={
            <p className="grid h-full place-items-center text-slate-500">
              Cargando el mapa…
            </p>
          }
        >
          <TrainMap
            trains={trains}
            shapes={shapes.data ?? null}
            stops={stops.data ?? null}
            bounds={stops.data ? boundsOf(stops.data) : null}
            selected={selected}
            onSelect={(tripId) => update({ tren: tripId })}
          />
        </Suspense>
        <div className="absolute top-3 left-3 flex max-w-[calc(100%-1.5rem)] flex-col gap-2.5 rounded-2xl bg-white/90 p-2.5 shadow-lg ring-1 ring-slate-900/5 backdrop-blur sm:max-w-md sm:p-3">
          <div className="flex flex-wrap items-center gap-x-4 gap-y-2">
            <NucleoSelect
              nucleos={nucleos.data ?? []}
              value={nucleo}
              onChange={(id) => update({ nucleo: id, tren: null })}
            />
            <LiveStatus connection={connection} live={live} />
            <button
              type="button"
              aria-expanded={legendOpen}
              aria-controls="delay-legend"
              onClick={() => setLegendOpen((open) => !open)}
              className="text-brand-600 text-sm font-medium sm:hidden"
            >
              Leyenda
            </button>
          </div>
          <div
            id="delay-legend"
            className={legendOpen ? undefined : 'hidden sm:block'}
          >
            <DelayLegend />
          </div>
        </div>
        {selected && (
          <div className="absolute inset-x-3 bottom-14 sm:inset-x-auto sm:top-3 sm:right-3 sm:bottom-auto sm:w-80">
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
  const dot = {
    connecting: 'bg-slate-400',
    open: 'bg-emerald-500',
    reconnecting: 'bg-amber-500',
    closed: 'bg-red-600',
  }[connection]
  return (
    <p
      role="status"
      className="flex items-center gap-2 text-sm text-slate-600 tabular-nums"
    >
      <span aria-hidden className="relative flex size-2">
        {connection === 'open' && (
          <span
            className={`live-ping absolute size-full rounded-full ${dot}`}
          />
        )}
        <span className={`relative size-2 rounded-full ${dot}`} />
      </span>
      {text}
    </p>
  )
}

function count(trains: number): string {
  return trains === 1 ? '1 tren' : `${trains} trenes`
}
