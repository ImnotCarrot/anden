import type { RouteObject } from 'react-router'
import { Layout } from './components/Layout'
import { AboutPage } from './pages/AboutPage'
import { LivePage } from './pages/LivePage'
import { NotFoundPage } from './pages/NotFoundPage'

export const routes: RouteObject[] = [
  {
    element: <Layout />,
    children: [
      { index: true, element: <LivePage /> },
      { path: 'acerca', element: <AboutPage /> },
      { path: '*', element: <NotFoundPage /> },
    ],
  },
]
