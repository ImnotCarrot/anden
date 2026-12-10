import { NavLink, Outlet } from 'react-router'

const linkClass = ({ isActive }: { isActive: boolean }) =>
  `shrink-0 rounded-full px-3 py-1.5 text-sm font-medium transition-colors ${
    isActive
      ? 'bg-white/15 text-white'
      : 'text-slate-300 hover:bg-white/10 hover:text-white'
  }`

const SECTIONS = [
  ['/', 'Mapa'],
  ['/estaciones', 'Estaciones'],
  ['/incidencias', 'Incidencias'],
  ['/puntualidad', 'Puntualidad'],
  ['/acerca', 'Acerca de'],
] as const

export function Layout() {
  return (
    <div className="text-ink flex min-h-dvh flex-col bg-slate-100">
      <header className="bg-ink/95 sticky top-0 z-20 shadow-sm backdrop-blur">
        <nav className="mx-auto flex max-w-7xl items-center gap-4 px-4 py-2.5">
          <NavLink
            to="/"
            className="flex shrink-0 items-center gap-2 text-lg font-semibold tracking-tight text-white"
          >
            <Logo />
            anden
          </NavLink>
          <div className="-mr-4 flex min-w-0 flex-1 [scrollbar-width:none] gap-1 overflow-x-auto pr-4">
            {SECTIONS.map(([to, name]) => (
              <NavLink key={to} to={to} end={to === '/'} className={linkClass}>
                {name}
              </NavLink>
            ))}
          </div>
        </nav>
      </header>
      <main className="mx-auto w-full max-w-7xl flex-1 px-4 py-6">
        <Outlet />
      </main>
      <Footer />
    </div>
  )
}

/** A platform edge with a train on it: the name of the project. */
function Logo() {
  return (
    <svg
      aria-hidden
      viewBox="0 0 24 24"
      className="bg-brand-500 size-7 rounded-lg p-1 text-white"
    >
      <rect x="6" y="3" width="12" height="13" rx="3.5" fill="currentColor" />
      <rect x="8.2" y="5.5" width="7.6" height="4.5" rx="1" fill="#2f7bf5" />
      <circle cx="9.3" cy="13" r="1.1" fill="#2f7bf5" />
      <circle cx="14.7" cy="13" r="1.1" fill="#2f7bf5" />
      <path
        d="M9 17.5 7.5 20M15 17.5l1.5 2.5M4 21h16"
        stroke="currentColor"
        strokeWidth="1.8"
        strokeLinecap="round"
      />
    </svg>
  )
}

/** Attribution required by Renfe Data's terms (docs/DATA_SOURCES.md). */
function Footer() {
  return (
    <footer className="border-t border-slate-200 bg-white text-sm text-slate-500">
      <p className="mx-auto max-w-7xl px-4 py-4">
        Origen de los datos: Renfe Operadora (
        <a
          className="underline hover:text-slate-800"
          href="https://data.renfe.com/"
        >
          data.renfe.com
        </a>
        ), licencia CC BY 4.0. anden es un proyecto independiente, sin relación
        con Renfe.
      </p>
    </footer>
  )
}
