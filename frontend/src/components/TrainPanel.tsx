import { Link } from 'react-router'
import type { Train, TrainStatus } from '../api/live'
import { DELAY_LEVELS, delayLevel, formatDelay } from '../live/delay'
import { formatTime } from '../live/time'
import { LineBadge } from './LineBadge'

const STATUS: Record<TrainStatus, string> = {
  stopped: 'Parado en',
  incoming: 'Llegando a',
  in_transit: 'De camino a',
}

interface Props {
  /** Undefined when the selected train is no longer in service. */
  train: Train | undefined
  onClose: () => void
}

export function TrainPanel({ train, onClose }: Props) {
  return (
    <aside
      aria-label="Tren seleccionado"
      className="rounded border border-slate-200 bg-white p-4 shadow-sm"
    >
      <div className="flex items-start justify-between gap-2">
        {train ? (
          <h2 className="flex flex-wrap items-center gap-2 font-semibold">
            <LineBadge line={train.line} />
            {train.destination
              ? `a ${train.destination}`
              : 'Destino desconocido'}
          </h2>
        ) : (
          <h2 className="font-semibold">Tren fuera de servicio</h2>
        )}
        <button
          type="button"
          onClick={onClose}
          aria-label="Cerrar"
          className="px-1 text-slate-600 hover:text-slate-900"
        >
          ✕
        </button>
      </div>
      {train ? (
        <TrainDetails train={train} />
      ) : (
        <p className="mt-2 text-slate-600">
          Este tren ya no aparece en los datos de Renfe.
        </p>
      )}
    </aside>
  )
}

function TrainDetails({ train }: { train: Train }) {
  const level = DELAY_LEVELS[delayLevel(train)]
  return (
    <dl className="mt-3 grid grid-cols-[auto_1fr] gap-x-3 gap-y-1 text-sm">
      <dt className="text-slate-600">Tren</dt>
      <dd>{train.vehicle.label ?? train.vehicle.id}</dd>
      {train.stop && (
        <>
          <dt className="text-slate-600">{STATUS[train.status]}</dt>
          <dd>
            <Link className="underline" to={`/estaciones/${train.stop.id}`}>
              {train.stop.name ?? train.stop.id}
            </Link>
          </dd>
        </>
      )}
      {train.canceled ? (
        <>
          <dt className="text-slate-600">Estado</dt>
          <dd className="font-semibold">Cancelado</dd>
        </>
      ) : (
        <>
          <dt className="text-slate-600">Hora prevista</dt>
          <dd>{formatTime(train.scheduledAt)}</dd>
          <dt className="text-slate-600">Hora estimada</dt>
          <dd>{formatTime(train.expectedAt)}</dd>
          <dt className="text-slate-600">Retraso</dt>
          <dd className="flex items-center gap-1.5">
            <span
              aria-hidden
              className="inline-block size-2.5 rounded-full"
              style={{ backgroundColor: level.color }}
            />
            {formatDelay(train.delay)}
          </dd>
        </>
      )}
      <dt className="text-slate-600">Posición</dt>
      <dd>a las {formatTime(train.positionAt, true)}</dd>
    </dl>
  )
}
