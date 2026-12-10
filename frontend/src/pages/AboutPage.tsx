export function AboutPage() {
  return (
    <article className="max-w-prose space-y-4">
      <h1 className="text-3xl font-semibold tracking-tight">Acerca de anden</h1>
      <p>
        anden muestra los trenes de Cercanías de Renfe en tiempo real y guarda
        un histórico propio de puntualidad.
      </p>
      <h2 className="text-lg font-semibold tracking-tight">Datos</h2>
      <p>
        Origen de los datos: Renfe Operadora (
        <a className="underline" href="https://data.renfe.com/">
          data.renfe.com
        </a>
        ), licencia{' '}
        <a
          className="underline"
          href="https://creativecommons.org/licenses/by/4.0/"
        >
          CC BY 4.0
        </a>
        . Los retrasos se muestran tal como los publica Renfe y la información
        es orientativa. La puntualidad es elaboración propia de anden a partir
        de esos datos.
      </p>
      <p>anden es un proyecto independiente, sin relación con Renfe.</p>
    </article>
  )
}
