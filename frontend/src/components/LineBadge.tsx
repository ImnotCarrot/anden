import type { Line } from '../api/live'

export function LineBadge({ line }: { line: Line | null }) {
  if (!line) {
    return <span className="text-slate-600">Línea desconocida</span>
  }
  return (
    <span
      className="inline-block rounded px-1.5 py-0.5 text-sm font-bold"
      style={{
        backgroundColor: line.color ?? '#e2e8f0',
        color: line.textColor ?? '#0f172a',
      }}
    >
      {line.name}
    </span>
  )
}
