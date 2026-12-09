import { http, HttpResponse } from 'msw'
import type { Nucleo } from '../api/nucleos'

export const nucleos: Nucleo[] = [
  { id: '10', name: 'Madrid', routes: 12, stops: 96 },
  { id: '41', name: 'Murcia/Alicante', routes: 3, stops: 31 },
]

export const handlers = [
  http.get('/api/nucleos', () => HttpResponse.json(nucleos)),
]
