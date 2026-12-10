import type { Nucleo } from '../api/nucleos'

interface Props {
  nucleos: Nucleo[]
  value: string
  onChange: (nucleo: string) => void
}

export function NucleoSelect({ nucleos, value, onChange }: Props) {
  return (
    <label className="flex items-center gap-2">
      <span className="text-sm font-semibold text-slate-700">Núcleo</span>
      <span className="relative">
        <select
          value={value}
          onChange={(event) => onChange(event.target.value)}
          className="appearance-none rounded-lg border border-slate-300 bg-white py-1.5 pr-8 pl-3 font-medium shadow-xs transition-colors hover:border-slate-400"
        >
          {nucleos.map((nucleo) => (
            <option key={nucleo.id} value={nucleo.id}>
              {nucleo.name}
            </option>
          ))}
        </select>
        <svg
          aria-hidden
          viewBox="0 0 20 20"
          className="pointer-events-none absolute top-1/2 right-2.5 size-4 -translate-y-1/2 text-slate-500"
        >
          <path
            d="m5 7.5 5 5 5-5"
            fill="none"
            stroke="currentColor"
            strokeWidth="1.8"
            strokeLinecap="round"
            strokeLinejoin="round"
          />
        </svg>
      </span>
    </label>
  )
}
