import { setupServer } from 'msw/node'
import { handlers } from './handlers'

/** Network for the tests: only the handlers below answer, nothing goes out. */
export const server = setupServer(...handlers)
