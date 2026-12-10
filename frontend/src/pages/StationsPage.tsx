import { useQuery } from '@tanstack/react-query'
import { useState } from 'react'
import { Link } from 'react-router'
import { stopsQuery } from '../api/stops'
import { NucleoPicker } from '../components/NucleoPicker'
import { matching } from '../live/stations'

export function StationsPage() {
  return (
    <section className="flex max-w-2xl flex-col gap-4">
      <h1 className="text-3xl font-semibold tracking-tight">Estaciones</h1>
      <NucleoPicker>{(nucleo) => <StationList nucleo={nucleo} />}</NucleoPicker>
    </section>
  )
}

function StationList({ nucleo }: { nucleo: string }) {
  const stops = useQuery(stopsQuery(nucleo))
  const [search, setSearch] = useState('')
  const found = matching(stops.data ?? [], search)

  return (
    <>
      <label className="flex flex-col gap-1">
        <span className="font-semibold">Buscar estación</span>
        <input
          type="search"
          value={search}
          onChange={(event) => setSearch(event.target.value)}
          placeholder="Atocha, Sol, Fuenlabrada…"
          className="rounded-xl border border-slate-300 bg-white px-4 py-2.5 shadow-xs transition-colors placeholder:text-slate-400 hover:border-slate-400"
        />
      </label>
      {stops.isPending ? (
        <p className="text-slate-600">Cargando estaciones…</p>
      ) : stops.isError ? (
        <p role="alert">No se han podido cargar las estaciones.</p>
      ) : found.length === 0 ? (
        <p className="text-slate-600">Ninguna estación coincide.</p>
      ) : (
        <ul
          aria-label="Estaciones"
          className="divide-y divide-slate-100 overflow-hidden rounded-2xl bg-white shadow-sm ring-1 ring-slate-900/5"
        >
          {found.map((stop) => (
            <li key={stop.id}>
              <Link
                to={`/estaciones/${stop.id}`}
                className="hover:bg-brand-50 hover:text-brand-700 flex items-center justify-between px-4 py-3 font-medium transition-colors"
              >
                {stop.name}
              </Link>
            </li>
          ))}
        </ul>
      )}
    </>
  )
}
