import { EventSource } from 'eventsource'

// Neither Node nor jsdom have EventSource, and MSW needs it before the
// handlers are built. MSW answers this one's requests.
globalThis.EventSource ??=
  EventSource as unknown as typeof globalThis.EventSource
