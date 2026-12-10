import { DELAY_LEVELS } from '../live/delay'

export function DelayLegend() {
  return (
    <ul
      aria-label="Leyenda"
      className="flex flex-wrap gap-x-3 gap-y-1 text-xs text-slate-600"
    >
      {Object.entries(DELAY_LEVELS).map(([level, { label, color }]) => (
        <li key={level} className="flex items-center gap-1.5">
          <span
            aria-hidden
            className="inline-block size-2.5 rounded-full ring-2 ring-white"
            style={{ backgroundColor: color }}
          />
          {label}
        </li>
      ))}
    </ul>
  )
}
