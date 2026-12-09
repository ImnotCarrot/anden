import { Link } from 'react-router'

export function NotFoundPage() {
  return (
    <section>
      <h1 className="text-2xl font-bold">Página no encontrada</h1>
      <p className="mt-2">
        <Link className="underline" to="/">
          Volver al inicio
        </Link>
      </p>
    </section>
  )
}
