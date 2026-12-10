import type { Line } from '../api/live'

/** A line of a train, a departure or a notice. */
type BadgeLine = Pick<Line, 'name' | 'color' | 'textColor'>

export function LineBadge({ line }: { line: BadgeLine | null }) {
  if (!line) {
    return <span className="text-slate-600">Línea desconocida</span>
  }
  return (
    <span
      className="inline-block min-w-8 rounded-md px-1.5 py-0.5 text-center text-sm leading-tight font-bold"
      style={{
        backgroundColor: line.color ?? '#e2e8f0',
        color: line.textColor ?? '#0f172a',
      }}
    >
      {line.name}
    </span>
  )
}
