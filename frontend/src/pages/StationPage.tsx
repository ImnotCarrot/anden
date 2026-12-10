import { useQuery } from '@tanstack/react-query'
import { Link, useParams } from 'react-router'
import { alertsQuery } from '../api/alerts'
import { ApiError } from '../api/client'
import { departuresQuery, type Departure } from '../api/departures'
import { AlertCard } from '../components/AlertCard'
import { LineBadge } from '../components/LineBadge'
import {
  DELAY_LEVELS,
  delayLevel,
  formatDelay,
  LATE_SECONDS,
} from '../live/delay'
import { formatTime } from '../live/time'

export function StationPage() {
  const { id = '' } = useParams()
  const board = useQuery(departuresQuery(id))
  const alerts = useQuery(alertsQuery({ stop: id }))

  if (board.error instanceof ApiError && board.error.status === 404) {
    return (
      <section>
        <h1 className="text-3xl font-semibold tracking-tight">
          Estación desconocida
        </h1>
        <p className="mt-2">
          No hay ninguna estación «{id}» con servicio.{' '}
          <Link className="underline" to="/estaciones">
            Buscar una estación
          </Link>
        </p>
      </section>
    )
  }

  return (
    <section className="flex max-w-3xl flex-col gap-4">
      <div>
        <p className="text-sm">
          <Link className="text-slate-600 underline" to="/estaciones">
            Estaciones
          </Link>
        </p>
        <h1 className="text-3xl font-semibold tracking-tight">
          {board.data?.stop.name ?? 'Estación'}
        </h1>
        {board.data && (
          <p role="status" className="text-sm text-slate-600">
            Actualizado a las {formatTime(board.data.generatedAt, true)}
          </p>
        )}
      </div>

      {alerts.data && alerts.data.alerts.length > 0 && (
        <section
          aria-labelledby="station-alerts"
          className="flex flex-col gap-2"
        >
          <h2
            id="station-alerts"
            className="text-lg font-semibold tracking-tight"
          >
            Incidencias
          </h2>
          {alerts.data.alerts.map((alert) => (
            <AlertCard key={alert.id} alert={alert} />
          ))}
        </section>
      )}

      {board.isPending ? (
        <p className="text-slate-600">Cargando salidas…</p>
      ) : board.isError ? (
        <p role="alert">
          No se han podido cargar las salidas. Lo vuelvo a intentar en unos
          segundos.
        </p>
      ) : (
        <DepartureBoard departures={board.data.departures} />
      )}
    </section>
  )
}

function DepartureBoard({ departures }: { departures: Departure[] }) {
  if (departures.length === 0) {
    return (
      <p className="text-slate-600">No hay salidas en las próximas 3 horas.</p>
    )
  }
  return (
    <div>
      <table className="bg-ink w-full border-collapse overflow-hidden rounded-2xl text-left text-slate-50 shadow-lg">
        <caption className="mb-2 text-left text-lg font-semibold text-slate-900">
          Próximas salidas
        </caption>
        <thead className="bg-white/5 text-xs tracking-wider text-slate-400 uppercase">
          <tr>
            <th scope="col" className="px-4 py-2.5 font-medium">
              Hora
            </th>
            <th scope="col" className="px-2 py-2 font-medium">
              Línea
            </th>
            <th scope="col" className="px-2 py-2 font-medium">
              Destino
            </th>
            <th scope="col" className="px-4 py-2.5 font-medium">
              Estado
            </th>
          </tr>
        </thead>
        <tbody className="divide-y divide-white/10">
          {departures.map((departure) => (
            <DepartureRow key={departure.tripId} departure={departure} />
          ))}
        </tbody>
      </table>
      <p className="mt-2 text-sm text-slate-600">
        Renfe solo da el retraso hasta la próxima parada de cada tren, y aquí lo
        aplico al resto del recorrido. Las horas estimadas son orientativas.
      </p>
    </div>
  )
}

function DepartureRow({ departure }: { departure: Departure }) {
  const level = delayLevel(departure)
  const moved =
    !departure.canceled &&
    departure.delay !== null &&
    Math.abs(departure.delay) >= LATE_SECONDS
  return (
    <tr className={departure.canceled ? 'text-slate-400' : undefined}>
      <td className="px-4 py-3 align-top whitespace-nowrap tabular-nums">
        {moved ? (
          <>
            <span className="font-semibold text-amber-300">
              {formatTime(departure.expectedAt)}
            </span>
            <span className="block text-xs text-slate-400">
              <span className="sr-only">prevista a las </span>
              <s>{formatTime(departure.scheduledAt)}</s>
            </span>
          </>
        ) : (
          <span className="font-semibold">
            {formatTime(departure.scheduledAt)}
          </span>
        )}
      </td>
      <td className="px-2 py-3 align-top">
        <LineBadge line={departure.line} />
      </td>
      <td className="px-2 py-3 align-top font-medium break-words">
        {departure.destination ?? 'Destino desconocido'}
      </td>
      <td className="px-4 py-3 align-top text-sm">
        <span className="flex items-center gap-1.5">
          <span
            aria-hidden
            className="inline-block size-2.5 shrink-0 rounded-full ring-1 ring-white/50"
            style={{ backgroundColor: DELAY_LEVELS[level].color }}
          />
          {departure.canceled ? 'Cancelado' : formatDelay(departure.delay)}
        </span>
      </td>
    </tr>
  )
}
