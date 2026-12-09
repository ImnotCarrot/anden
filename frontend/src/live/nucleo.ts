import { useSearchParams } from 'react-router'

/** Madrid: the núcleo with most trains, shown when the URL names none. */
export const DEFAULT_NUCLEO = '10'

/** The núcleo in the URL (`?nucleo=`), Madrid if there is none. */
export function useNucleoParam(): [string, (nucleo: string | null) => void] {
  const [params, setParams] = useSearchParams()
  const nucleo = params.get('nucleo') ?? DEFAULT_NUCLEO
  const setNucleo = (id: string | null) =>
    setParams(id === null ? {} : { nucleo: id })
  return [nucleo, setNucleo]
}
