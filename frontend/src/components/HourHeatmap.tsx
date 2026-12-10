import type { HourStats } from '../api/punctuality'
import {
  formatCount,
  formatShare,
  onTimeShare,
  WEEKDAYS,
} from '../punctuality/stats'

/**
 * Steps of the share on time, light to dark in one hue. Most cells sit
 * between 60 % and 100 %, so the steps are narrower at the top.
 */
const HEAT_STEPS = [
  { from: 0, color: '#f0fdf4', ink: '#0f172a', label: 'Menos del 50 %' },
  { from: 0.5, color: '#bbf7d0', ink: '#0f172a', label: '50–70 %' },
  { from: 0.7, color: '#4ade80', ink: '#0f172a', label: '70–85 %' },
  { from: 0.85, color: '#16a34a', ink: '#ffffff', label: '85–95 %' },
  { from: 0.95, color: '#14532d', ink: '#ffffff', label: '95 % o más' },
] as const

function step(share: number) {
  return HEAT_STEPS.findLast((s) => share >= s.from) ?? HEAT_STEPS[0]
}

/**
 * Hours in service order: a service day starts at 04:00 and the trains after
 * midnight (0-3) belong to the day before.
 */
function serviceOrder(hour: number) {
  return hour < 4 ? hour + 24 : hour
}

/** Share on time by weekday and hour of the scheduled departure. */
export function HourHeatmap({ hours }: { hours: HourStats[] }) {
  const seen = hours.filter((h) => h.stats.observed > 0)
  const columns = [...new Set(seen.map((h) => h.hour))].sort(
    (a, b) => serviceOrder(a) - serviceOrder(b),
  )
  const cell = new Map(seen.map((h) => [`${h.weekday}-${h.hour}`, h.stats]))

  if (columns.length === 0) {
    return (
      <p className="text-slate-600">No hay salidas vistas en el periodo.</p>
    )
  }
  return (
    <div className="flex flex-col gap-2">
      <div className="overflow-x-auto">
        <table className="border-separate border-spacing-0.5 text-xs">
          <caption className="sr-only">
            Porcentaje de salidas en hora por día de la semana y hora de salida
            prevista
          </caption>
          <thead>
            <tr>
              <td />
              {columns.map((hour) => (
                <th
                  key={hour}
                  scope="col"
                  className="min-w-9 px-0.5 font-normal text-slate-600"
                >
                  {String(hour).padStart(2, '0')}
                </th>
              ))}
            </tr>
          </thead>
          <tbody>
            {WEEKDAYS.map((weekday, i) => (
              <tr key={weekday}>
                <th
                  scope="row"
                  className="pr-2 text-left font-normal whitespace-nowrap text-slate-600"
                >
                  {weekday}
                </th>
                {columns.map((hour) => {
                  const stats = cell.get(`${i + 1}-${hour}`)
                  if (!stats) {
                    return (
                      <td
                        key={hour}
                        className="h-8 rounded bg-slate-100 text-center text-slate-400"
                      >
                        <span aria-label="Sin salidas vistas">·</span>
                      </td>
                    )
                  }
                  const share = onTimeShare(stats)!
                  const { color, ink } = step(share)
                  return (
                    <td
                      key={hour}
                      title={`${weekday}, de ${hour}:00 a ${hour}:59: ${formatShare(share)} en hora de ${formatCount(stats.observed)} salidas vistas`}
                      className="h-8 rounded text-center tabular-nums"
                      style={{ backgroundColor: color, color: ink }}
                    >
                      {Math.round(share * 100)}
                    </td>
                  )
                })}
              </tr>
            ))}
          </tbody>
        </table>
      </div>
      <ul
        aria-label="Leyenda del mapa de calor"
        className="flex flex-wrap gap-x-4 gap-y-1 text-sm"
      >
        {HEAT_STEPS.map((s) => (
          <li key={s.label} className="flex items-center gap-1.5">
            <span
              aria-hidden
              className="inline-block size-3 rounded-sm ring-1 ring-slate-300"
              style={{ backgroundColor: s.color }}
            />
            {s.label}
          </li>
        ))}
      </ul>
    </div>
  )
}
