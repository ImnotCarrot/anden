import { useQuery } from '@tanstack/react-query'
import { nucleosQuery } from '../api/nucleos'

export function HomePage() {
  const { data, isPending, isError, error, refetch } = useQuery(nucleosQuery)

  return (
    <section>
      <h1 className="text-2xl font-bold">Núcleos de Cercanías</h1>
      {isPending && <p className="mt-4 text-slate-600">Cargando…</p>}
      {isError && (
        <div
          role="alert"
          className="mt-4 rounded border border-red-200 bg-red-50 p-3"
        >
          <p>No se han podido cargar los núcleos: {error.message}</p>
          <button
            type="button"
            className="mt-2 underline"
            onClick={() => void refetch()}
          >
            Reintentar
          </button>
        </div>
      )}
      {data && (
        <ul className="mt-4 grid gap-3 sm:grid-cols-2 lg:grid-cols-3">
          {data.map((nucleo) => (
            <li
              key={nucleo.id}
              className="rounded border border-slate-200 bg-white p-3"
            >
              <p className="font-semibold">{nucleo.name}</p>
              <p className="text-sm text-slate-600">
                {nucleo.routes} {nucleo.routes === 1 ? 'línea' : 'líneas'} ·{' '}
                {nucleo.stops} {nucleo.stops === 1 ? 'estación' : 'estaciones'}
              </p>
            </li>
          ))}
        </ul>
      )}
    </section>
  )
}
