import { NavLink, Outlet } from 'react-router'

const linkClass = ({ isActive }: { isActive: boolean }) =>
  isActive
    ? 'font-semibold text-slate-900'
    : 'text-slate-600 hover:text-slate-900'

export function Layout() {
  return (
    <div className="flex min-h-dvh flex-col bg-slate-50 text-slate-900">
      <header className="border-b border-slate-200 bg-white">
        <nav className="mx-auto flex max-w-5xl items-center gap-6 px-4 py-3">
          <NavLink to="/" className="text-lg font-bold tracking-tight">
            anden
          </NavLink>
          <NavLink to="/" end className={linkClass}>
            Núcleos
          </NavLink>
          <NavLink to="/acerca" className={linkClass}>
            Acerca de
          </NavLink>
        </nav>
      </header>
      <main className="mx-auto w-full max-w-5xl flex-1 px-4 py-6">
        <Outlet />
      </main>
      <Footer />
    </div>
  )
}

/** Attribution required by Renfe Data's terms (docs/DATA_SOURCES.md). */
function Footer() {
  return (
    <footer className="border-t border-slate-200 bg-white text-sm text-slate-600">
      <p className="mx-auto max-w-5xl px-4 py-3">
        Origen de los datos: Renfe Operadora (
        <a className="underline" href="https://data.renfe.com/">
          data.renfe.com
        </a>
        ), licencia CC BY 4.0. anden es un proyecto independiente, sin relación
        con Renfe.
      </p>
    </footer>
  )
}
