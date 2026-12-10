import { Link } from 'react-router'
import type { Alert } from '../api/alerts'
import { formatDateTime } from '../live/time'
import { LineBadge } from './LineBadge'

/**
 * A Renfe notice. The text goes as Renfe publishes it (D-018): tags,
 * line breaks and the Basque half included.
 */
export function AlertCard({ alert }: { alert: Alert }) {
  const text = alert.description?.trim() || alert.header?.trim()
  return (
    <article
      aria-labelledby={`alert-${alert.id}`}
      className="rounded-2xl border-l-4 border-amber-400 bg-white p-4 shadow-sm ring-1 ring-slate-900/5"
    >
      <h3 id={`alert-${alert.id}`} className="sr-only">
        Aviso {alert.id}
      </h3>
      {alert.lines.length > 0 && (
        <ul aria-label="Líneas afectadas" className="mb-2 flex flex-wrap gap-1">
          {alert.lines.map((line) => (
            <li key={`${line.nucleo}-${line.name}`}>
              <LineBadge line={line} />
            </li>
          ))}
        </ul>
      )}
      {alert.stops.length > 0 && (
        <ul
          aria-label="Estaciones afectadas"
          className="mb-2 flex flex-wrap gap-x-3 text-sm font-semibold"
        >
          {alert.stops.map((stop) => (
            <li key={stop.id}>
              {stop.name ? (
                <Link className="underline" to={`/estaciones/${stop.id}`}>
                  {stop.name}
                </Link>
              ) : (
                `Estación ${stop.id}`
              )}
            </li>
          ))}
        </ul>
      )}
      <p className="break-words whitespace-pre-line">
        {text ?? 'Renfe no da más detalles.'}
      </p>
      {alert.activeSince && (
        <p className="mt-2 text-sm text-slate-600">
          Desde el {formatDateTime(alert.activeSince)}
          {alert.activeUntil &&
            ` hasta el ${formatDateTime(alert.activeUntil)}`}
        </p>
      )}
    </article>
  )
}
