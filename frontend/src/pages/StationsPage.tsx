import { useQuery } from '@tanstack/react-query'
import { useState } from 'react'
import { Link } from 'react-router'
import { stopsQuery } from '../api/stops'
import { NucleoPicker } from '../components/NucleoPicker'
import { matching } from '../live/stations'

export function StationsPage() {
  return (
    <section className="flex max-w-2xl flex-col gap-4">
      <h1 className="text-2xl font-bold">Estaciones</h1>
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
          className="rounded border border-slate-300 bg-white px-3 py-2"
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
          className="divide-y divide-slate-200 rounded border border-slate-200 bg-white"
        >
          {found.map((stop) => (
            <li key={stop.id}>
              <Link
                to={`/estaciones/${stop.id}`}
                className="block px-3 py-2.5 hover:bg-slate-50"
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
