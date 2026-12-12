import { useUrlParams } from '../urlParams'

/** Madrid: the núcleo with most trains, shown when the URL names none. */
export const DEFAULT_NUCLEO = '10'

/** The núcleo in the URL (`?nucleo=`), Madrid if there is none. */
export function useNucleoParam(): [string, (nucleo: string | null) => void] {
  const [params, update] = useUrlParams()
  const nucleo = params.get('nucleo') ?? DEFAULT_NUCLEO
  return [nucleo, (id) => update({ nucleo: id })]
}
