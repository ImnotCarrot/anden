import { useQuery } from '@tanstack/react-query'
import { lazy, Suspense, type ReactNode } from 'react'
import { Link, useSearchParams } from 'react-router'
import { nucleosQuery } from '../api/nucleos'
import {
  punctualityQuery,
  type DayStats,
  type LineStats,
  type PunctualityResponse,
  type Stats,
  type StopStats,
} from '../api/punctuality'
import { HourHeatmap } from '../components/HourHeatmap'
import { LineBadge } from '../components/LineBadge'
import { NucleoSelect } from '../components/NucleoSelect'
import { DELAY_LEVELS } from '../live/delay'
import { DEFAULT_NUCLEO } from '../live/nucleo'
import {
  coverage,
  DEFAULT_PERIOD,
  formatCount,
  formatDay,
  formatLongDay,
  formatSeconds,
  formatShare,
  MIN_OBSERVED,
  onTimeShare,
  PERIODS,
  rank,
  type Period,
} from '../punctuality/stats'

const DailyChart = lazy(() => import('../components/DailyChart'))

/** Stations shown at each end of the ranking. */
const STATIONS_SHOWN = 10

/** Núcleo and period from the URL (`?nucleo=10&dias=30`). */
function usePunctualityParams() {
  const [params, setParams] = useSearchParams()
  const nucleo = params.get('nucleo') ?? DEFAULT_NUCLEO
  const days = Number(params.get('dias'))
  const period: Period = PERIODS.find((p) => p === days) ?? DEFAULT_PERIOD
  const update = (next: { nucleo?: string; period?: Period }) => {
    const n = next.nucleo ?? nucleo
    const p = next.period ?? period
    setParams({
      ...(n === DEFAULT_NUCLEO ? {} : { nucleo: n }),
      ...(p === DEFAULT_PERIOD ? {} : { dias: String(p) }),
    })
  }
  return { nucleo, period, update }
}

export function PunctualityPage() {
  const { nucleo, period, update } = usePunctualityParams()
  const nucleos = useQuery(nucleosQuery)
  const known = !nucleos.data || nucleos.data.some((n) => n.id === nucleo)

  return (
    <section className="flex flex-col gap-6">
      <div className="flex flex-col gap-2">
        <h1 className="text-3xl font-semibold tracking-tight">Puntualidad</h1>
        <p className="max-w-3xl text-slate-700">
          Elaboración propia de anden: cada salida de un tren que veo en tiempo
          real, con el retraso que da Renfe en ese momento. Renfe no publica
          estos datos. Cómo los calculo está al final de la página.
        </p>
      </div>
      <div className="flex flex-wrap items-center gap-x-6 gap-y-3">
        <NucleoSelect
          nucleos={nucleos.data ?? []}
          value={nucleo}
          onChange={(n) => update({ nucleo: n })}
        />
        <div
          role="group"
          aria-label="Periodo"
          className="flex overflow-hidden rounded-full bg-white p-0.5 shadow-xs ring-1 ring-slate-300"
        >
          {PERIODS.map((p) => (
            <button
              key={p}
              type="button"
              aria-pressed={p === period}
              onClick={() => update({ period: p })}
              className={
                p === period
                  ? 'bg-ink rounded-full px-3.5 py-1 text-sm font-medium text-white'
                  : 'rounded-full px-3.5 py-1 text-sm font-medium text-slate-600 hover:text-slate-900'
              }
            >
              {p} días
            </button>
          ))}
        </div>
      </div>
      {known ? (
        <Report nucleo={nucleo} period={period} />
      ) : (
        <p role="alert">
          No existe el núcleo «{nucleo}».{' '}
          <button
            type="button"
            className="underline"
            onClick={() => update({ nucleo: DEFAULT_NUCLEO })}
          >
            Ver Madrid
          </button>
        </p>
      )}
      <Method />
    </section>
  )
}

function Report({ nucleo, period }: { nucleo: string; period: Period }) {
  const report = useQuery(punctualityQuery(nucleo, period))

  if (report.isPending) {
    return <p className="text-slate-600">Cargando la puntualidad…</p>
  }
  if (report.isError) {
    return <p role="alert">No se ha podido cargar la puntualidad.</p>
  }
  const data = report.data
  if (data.aggregatedDays === 0) {
    return <NoDays data={data} />
  }
  return (
    <>
      <p role="status" className="text-sm text-slate-600">
        Del {formatLongDay(data.from)} al {formatLongDay(data.to)} ·{' '}
        {data.aggregatedDays === 1
          ? '1 día con datos'
          : `${data.aggregatedDays} días con datos`}
      </p>
      <Summary stats={data.summary} />
      <Panel title="Evolución diaria">
        <p className="text-sm text-slate-600">
          Reparto de las salidas vistas cada día según su retraso.
        </p>
        <Suspense fallback={<div className="h-[280px]" aria-hidden="true" />}>
          <DailyChart days={data.days} />
        </Suspense>
        <DailyTable days={data.days} />
      </Panel>
      <Panel title="Por día de la semana y hora">
        <p className="text-sm text-slate-600">
          Porcentaje de salidas en hora según la hora prevista de salida.
        </p>
        <HourHeatmap hours={data.hours} />
      </Panel>
      <div className="grid gap-6 lg:grid-cols-2">
        <Panel title="Líneas">
          <LineRanking lines={data.lines} />
        </Panel>
        <Panel title="Estaciones">
          <StationRanking stops={data.stops} />
        </Panel>
      </div>
    </>
  )
}

function NoDays({ data }: { data: PunctualityResponse }) {
  return (
    <p role="status" className="max-w-3xl">
      {data.available
        ? `No hay datos del ${formatLongDay(data.from)} al ${formatLongDay(data.to)}. Hay datos del ${formatLongDay(data.available.first)} al ${formatLongDay(data.available.last)}.`
        : 'Todavía no hay datos de puntualidad. Cada noche agrego las salidas del día anterior, así que aparecerán mañana.'}
    </p>
  )
}

function Panel({ title, children }: { title: string; children: ReactNode }) {
  return (
    <section className="flex flex-col gap-3 rounded-2xl bg-white p-5 shadow-sm ring-1 ring-slate-900/5">
      <h2 className="text-lg font-semibold tracking-tight">{title}</h2>
      {children}
    </section>
  )
}

function Summary({ stats }: { stats: Stats }) {
  const seen = coverage(stats)
  return (
    <dl className="grid grid-cols-2 gap-3 md:grid-cols-4">
      <Tile label="En hora" value={formatShare(onTimeShare(stats))}>
        menos de 1 min de retraso
      </Tile>
      <Tile
        label="Más de 5 min tarde"
        value={formatShare(
          stats.observed ? stats.veryLate / stats.observed : null,
        )}
      >
        de las salidas vistas
      </Tile>
      <Tile label="Retraso medio" value={formatSeconds(stats.meanDelay)}>
        máximo: {formatSeconds(stats.maxDelay)}
      </Tile>
      <Tile label="Salidas vistas" value={formatCount(stats.observed)}>
        {stats.scheduled === null
          ? 'sin el horario de esos días'
          : `de ${formatCount(stats.scheduled)} previstas (${formatShare(seen)})`}
      </Tile>
    </dl>
  )
}

function Tile({
  label,
  value,
  children,
}: {
  label: string
  value: string
  children: ReactNode
}) {
  return (
    <div className="flex flex-col rounded-2xl bg-white p-4 shadow-sm ring-1 ring-slate-900/5">
      <dt className="text-sm text-slate-600">{label}</dt>
      <dd className="order-first text-3xl font-semibold tracking-tight tabular-nums">
        {value}
      </dd>
      <dd className="text-sm text-slate-600">{children}</dd>
    </div>
  )
}

/** Shares of the three delay levels as a thin bar, with the numbers in text. */
function DelayBar({ stats }: { stats: Stats }) {
  if (stats.observed === 0) return null
  const parts = [
    { n: stats.onTime, level: DELAY_LEVELS.on_time },
    { n: stats.late, level: DELAY_LEVELS.late },
    { n: stats.veryLate, level: DELAY_LEVELS.very_late },
  ]
  return (
    <div
      aria-hidden
      className="flex h-2 w-full min-w-16 gap-px overflow-hidden rounded-sm"
    >
      {parts.map(
        ({ n, level }) =>
          n > 0 && (
            <span
              key={level.label}
              style={{
                width: `${(n / stats.observed) * 100}%`,
                backgroundColor: level.color,
              }}
            />
          ),
      )}
    </div>
  )
}

function DailyTable({ days }: { days: DayStats[] }) {
  return (
    <details className="text-sm">
      <summary className="cursor-pointer text-slate-700">
        Ver como tabla
      </summary>
      <div className="mt-2 overflow-x-auto">
        <table className="w-full text-left tabular-nums">
          <caption className="sr-only">Puntualidad día a día</caption>
          <thead className="text-slate-600">
            <tr>
              <th scope="col" className="py-1 pr-3 font-normal">
                Día
              </th>
              <th scope="col" className="py-1 pr-3 font-normal">
                En hora
              </th>
              <th scope="col" className="py-1 pr-3 font-normal">
                1–5 min
              </th>
              <th scope="col" className="py-1 pr-3 font-normal">
                Más de 5 min
              </th>
              <th scope="col" className="py-1 pr-3 font-normal">
                Retraso medio
              </th>
              <th scope="col" className="py-1 font-normal">
                Vistas / previstas
              </th>
            </tr>
          </thead>
          <tbody>
            {days.map(({ date, stats }) => {
              const share = (n: number) =>
                formatShare(stats.observed ? n / stats.observed : null)
              return (
                <tr key={date} className="border-t border-slate-100">
                  <th scope="row" className="py-1 pr-3 font-normal">
                    {formatDay(date)}
                  </th>
                  <td className="py-1 pr-3">{share(stats.onTime)}</td>
                  <td className="py-1 pr-3">{share(stats.late)}</td>
                  <td className="py-1 pr-3">{share(stats.veryLate)}</td>
                  <td className="py-1 pr-3">
                    {formatSeconds(stats.meanDelay)}
                  </td>
                  <td className="py-1">
                    {formatCount(stats.observed)} /{' '}
                    {stats.scheduled === null
                      ? '—'
                      : formatCount(stats.scheduled)}
                  </td>
                </tr>
              )
            })}
          </tbody>
        </table>
      </div>
    </details>
  )
}

function LineRanking({ lines }: { lines: LineStats[] }) {
  const ranked = rank(lines)
  const rest = lines.length - ranked.length
  if (ranked.length === 0) {
    return <NotEnough what="línea" />
  }
  return (
    <>
      <table className="w-full text-left text-sm tabular-nums">
        <caption className="sr-only">
          Líneas de la más a la menos puntual
        </caption>
        <thead className="text-slate-600">
          <tr>
            <th scope="col" className="py-1 pr-3 font-normal">
              Línea
            </th>
            <th scope="col" className="py-1 pr-3 font-normal">
              En hora
            </th>
            <th scope="col" className="w-1/3 py-1 pr-3 font-normal">
              <span className="sr-only">Reparto</span>
            </th>
            <th scope="col" className="py-1 pr-3 font-normal">
              Retraso medio
            </th>
            <th scope="col" className="py-1 font-normal">
              Vistas
            </th>
          </tr>
        </thead>
        <tbody>
          {ranked.map((line) => (
            <tr
              key={`${line.nucleo}-${line.name}`}
              className="border-t border-slate-100"
            >
              <th scope="row" className="py-1.5 pr-3 font-normal">
                <LineBadge line={line} />
              </th>
              <td className="py-1.5 pr-3 font-semibold">
                {formatShare(onTimeShare(line.stats))}
              </td>
              <td className="py-1.5 pr-3">
                <DelayBar stats={line.stats} />
              </td>
              <td className="py-1.5 pr-3">
                {formatSeconds(line.stats.meanDelay)}
              </td>
              <td className="py-1.5">{formatCount(line.stats.observed)}</td>
            </tr>
          ))}
        </tbody>
      </table>
      {rest > 0 && <FewSeen count={rest} what={['línea', 'líneas']} />}
    </>
  )
}

function StationRanking({ stops }: { stops: StopStats[] }) {
  const ranked = rank(stops)
  if (ranked.length === 0) {
    return <NotEnough what="estación" />
  }
  const best = ranked.slice(0, STATIONS_SHOWN)
  const worst = ranked.slice(-STATIONS_SHOWN).reverse()
  const split = ranked.length > 2 * STATIONS_SHOWN
  return (
    <>
      <div className="grid gap-4 sm:grid-cols-2">
        <StationList title="Más puntuales" stops={split ? best : ranked} />
        {split && <StationList title="Menos puntuales" stops={worst} />}
      </div>
      {stops.length > ranked.length && (
        <FewSeen
          count={stops.length - ranked.length}
          what={['estación', 'estaciones']}
        />
      )}
    </>
  )
}

function StationList({ title, stops }: { title: string; stops: StopStats[] }) {
  return (
    <div>
      <h3 className="mb-1 font-semibold">{title}</h3>
      <ol aria-label={title} className="flex flex-col text-sm">
        {stops.map((stop) => (
          <li
            key={stop.id}
            className="flex items-baseline justify-between gap-3 border-t border-slate-100 py-1.5"
          >
            <Link to={`/estaciones/${stop.id}`} className="underline">
              {stop.name ?? `Estación ${stop.id}`}
            </Link>
            <span className="shrink-0 tabular-nums">
              <span className="font-semibold">
                {formatShare(onTimeShare(stop.stats))}
              </span>{' '}
              <span className="text-slate-600">
                · {formatSeconds(stop.stats.meanDelay)}
              </span>
            </span>
          </li>
        ))}
      </ol>
    </div>
  )
}

function NotEnough({ what }: { what: string }) {
  return (
    <p className="text-slate-600">
      Ninguna {what} tiene todavía {MIN_OBSERVED} salidas vistas.
    </p>
  )
}

function FewSeen({ count, what }: { count: number; what: [string, string] }) {
  return (
    <p className="text-sm text-slate-600">
      {count === 1
        ? `Hay 1 ${what[0]} con menos de ${MIN_OBSERVED} salidas vistas, que no entra en el ranking.`
        : `Hay ${count} ${what[1]} con menos de ${MIN_OBSERVED} salidas vistas, que no entran en el ranking.`}
    </p>
  )
}

function Method() {
  return (
    <section className="flex max-w-3xl flex-col gap-2 text-sm text-slate-700">
      <h2 className="text-lg font-semibold text-slate-900">Cómo lo calculo</h2>
      <p>
        Cada 30 segundos leo las posiciones y los retrasos que publica Renfe.
        Cuando veo que un tren ha salido de una estación, apunto el retraso que
        Renfe da en ese momento. Renfe da el retraso en minutos enteros, así que
        «en hora» quiere decir que sale con menos de 1 minuto de retraso (los
        adelantos cuentan como en hora).
      </p>
      <p>
        No veo todas las salidas: si entre dos lecturas un tren sale de una
        estación y ya está llegando a la siguiente, o el feed no lo trae, esa
        salida no cuenta. Por eso enseño cuántas he visto de las que había en el
        horario.
      </p>
      <p>
        Cada noche agrego las salidas del día anterior por línea, estación y
        hora, así que el día de hoy no aparece. Las líneas y estaciones con
        menos de {MIN_OBSERVED} salidas vistas no entran en los rankings.
      </p>
    </section>
  )
}
