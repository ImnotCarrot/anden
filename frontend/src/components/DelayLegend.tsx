import { DELAY_LEVELS } from '../live/delay'

export function DelayLegend() {
  return (
    <ul aria-label="Leyenda" className="flex flex-wrap gap-x-4 gap-y-1 text-sm">
      {Object.entries(DELAY_LEVELS).map(([level, { label, color }]) => (
        <li key={level} className="flex items-center gap-1.5">
          <span
            aria-hidden
            className="inline-block size-3 rounded-full"
            style={{ backgroundColor: color }}
          />
          {label}
        </li>
      ))}
    </ul>
  )
}
