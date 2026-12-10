import type { RouteObject } from 'react-router'
import { Layout } from './components/Layout'
import { AboutPage } from './pages/AboutPage'
import { AlertsPage } from './pages/AlertsPage'
import { LivePage } from './pages/LivePage'
import { NotFoundPage } from './pages/NotFoundPage'
import { PunctualityPage } from './pages/PunctualityPage'
import { StationPage } from './pages/StationPage'
import { StationsPage } from './pages/StationsPage'

export const routes: RouteObject[] = [
  {
    element: <Layout />,
    children: [
      { index: true, element: <LivePage /> },
      { path: 'estaciones', element: <StationsPage /> },
      { path: 'estaciones/:id', element: <StationPage /> },
      { path: 'incidencias', element: <AlertsPage /> },
      { path: 'puntualidad', element: <PunctualityPage /> },
      { path: 'acerca', element: <AboutPage /> },
      { path: '*', element: <NotFoundPage /> },
    ],
  },
]
