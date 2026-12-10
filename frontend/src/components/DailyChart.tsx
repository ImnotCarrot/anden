import { Bar, BarChart, CartesianGrid, Tooltip, XAxis, YAxis } from 'recharts'
import type { DayStats } from '../api/punctuality'
import { DELAY_LEVELS } from '../live/delay'
import { formatDay, formatLongDay, formatShare } from '../punctuality/stats'

/** The three delay levels of a departure seen, stacked in this order. */
const SERIES = [
  { key: 'onTime', level: DELAY_LEVELS.on_time },
  { key: 'late', level: DELAY_LEVELS.late },
  { key: 'veryLate', level: DELAY_LEVELS.very_late },
] as const

type Row = Record<(typeof SERIES)[number]['key'], number> & {
  date: string
  observed: number
}

/**
 * Share of each delay level among the departures seen, day by day. Loaded
 * apart with the page (Recharts is ~half of the page's code); the same data is
 * also in a table next to it.
 */
export default function DailyChart({ days }: { days: DayStats[] }) {
  const rows: Row[] = days.map(({ date, stats }) => {
    const share = (n: number) => (stats.observed ? n / stats.observed : 0)
    return {
      date,
      observed: stats.observed,
      onTime: share(stats.onTime),
      late: share(stats.late),
      veryLate: share(stats.veryLate),
    }
  })
  return (
    <div className="flex flex-col gap-2">
      {/* In the stacking order, from the bottom up; the text stays in ink. */}
      <ul
        aria-label="Leyenda"
        className="flex flex-wrap gap-x-4 gap-y-1 text-sm"
      >
        {SERIES.map(({ key, level }) => (
          <li key={key} className="flex items-center gap-1.5">
            <span
              aria-hidden
              className="inline-block size-3 rounded-sm"
              style={{ backgroundColor: level.color }}
            />
            {level.label}
          </li>
        ))}
      </ul>
      <BarChart
        responsive
        data={rows}
        barCategoryGap={days.length > 40 ? 1 : '15%'}
        maxBarSize={56}
        style={{ width: '100%', height: 280 }}
        margin={{ top: 8, right: 8, bottom: 0, left: 0 }}
      >
        <CartesianGrid vertical={false} stroke="#e2e8f0" />
        <XAxis
          dataKey="date"
          tickFormatter={formatDay}
          tick={{ fontSize: 12, fill: '#475569' }}
          tickLine={false}
          axisLine={{ stroke: '#cbd5e1' }}
          minTickGap={16}
        />
        <YAxis
          domain={[0, 1]}
          ticks={[0, 0.25, 0.5, 0.75, 1]}
          tickFormatter={(v: number) => formatShare(v)}
          tick={{ fontSize: 12, fill: '#475569' }}
          tickLine={false}
          axisLine={false}
          width={44}
        />
        <Tooltip
          cursor={{ fill: '#f1f5f9' }}
          itemSorter={(item) => SERIES.findIndex((s) => s.key === item.dataKey)}
          itemStyle={{ color: '#0f172a' }}
          separator=": "
          labelFormatter={(date) => formatLongDay(String(date))}
          formatter={(value, name, item) =>
            (item.payload as Row).observed === 0
              ? ['—', name]
              : [formatShare(Number(value)), name]
          }
        />
        {SERIES.map(({ key, level }) => (
          <Bar
            key={key}
            dataKey={key}
            name={level.label}
            stackId="delay"
            fill={level.color}
            stroke="#ffffff"
            strokeWidth={1}
            isAnimationActive={false}
          />
        ))}
      </BarChart>
    </div>
  )
}
