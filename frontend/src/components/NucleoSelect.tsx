import type { Nucleo } from '../api/nucleos'

interface Props {
  nucleos: Nucleo[]
  value: string
  onChange: (nucleo: string) => void
}

export function NucleoSelect({ nucleos, value, onChange }: Props) {
  return (
    <label className="flex items-center gap-2">
      <span className="font-semibold">Núcleo</span>
      <select
        value={value}
        onChange={(event) => onChange(event.target.value)}
        className="rounded border border-slate-300 bg-white px-2 py-1"
      >
        {nucleos.map((nucleo) => (
          <option key={nucleo.id} value={nucleo.id}>
            {nucleo.name}
          </option>
        ))}
      </select>
    </label>
  )
}
