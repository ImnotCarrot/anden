import type { Stop } from '../api/stops'

/** Stations whose name contains the search, ignoring case and accents. */
export function matching(stops: Stop[], search: string): Stop[] {
  const wanted = fold(search.trim())
  return stops
    .filter((stop) => fold(stop.name).includes(wanted))
    .toSorted((a, b) => a.name.localeCompare(b.name, 'es'))
}

function fold(text: string): string {
  return text
    .normalize('NFD')
    .replace(/\p{Diacritic}/gu, '')
    .toLowerCase()
}
