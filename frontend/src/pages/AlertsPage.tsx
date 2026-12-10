import { useQuery } from '@tanstack/react-query'
import { alertsQuery } from '../api/alerts'
import { AlertCard } from '../components/AlertCard'
import { NucleoPicker } from '../components/NucleoPicker'
import { formatTime } from '../live/time'

export function AlertsPage() {
  return (
    <section className="flex max-w-3xl flex-col gap-4">
      <h1 className="text-3xl font-semibold tracking-tight">Incidencias</h1>
      <NucleoPicker>{(nucleo) => <AlertList nucleo={nucleo} />}</NucleoPicker>
    </section>
  )
}

function AlertList({ nucleo }: { nucleo: string }) {
  const alerts = useQuery(alertsQuery({ nucleo }))

  if (alerts.isPending) {
    return <p className="text-slate-600">Cargando incidencias…</p>
  }
  if (alerts.isError) {
    return <p role="alert">No se han podido cargar las incidencias.</p>
  }
  const { alerts: list, feedTimestamp } = alerts.data
  return (
    <>
      <p role="status" className="text-sm text-slate-600">
        {list.length === 1 ? '1 aviso' : `${list.length} avisos`}
        {feedTimestamp &&
          ` · publicados por Renfe a las ${formatTime(feedTimestamp, true)}`}
      </p>
      {list.length === 0 ? (
        <p>No hay incidencias en este núcleo.</p>
      ) : (
        <div className="flex flex-col gap-2">
          {list.map((alert) => (
            <AlertCard key={alert.id} alert={alert} />
          ))}
        </div>
      )}
    </>
  )
}
