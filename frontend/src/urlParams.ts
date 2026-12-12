import { useSearchParams } from 'react-router'

/** New values for some query parameters; null removes the parameter. */
export type ParamChanges = Record<string, string | null>

/** The URL's query parameters, and a setter that leaves the others as they are. */
export function useUrlParams(): [
  URLSearchParams,
  (changes: ParamChanges) => void,
] {
  const [params, setParams] = useSearchParams()
  const update = (changes: ParamChanges) =>
    setParams((current) => {
      const next = new URLSearchParams(current)
      for (const [key, value] of Object.entries(changes)) {
        if (value === null) next.delete(key)
        else next.set(key, value)
      }
      return next
    })
  return [params, update]
}
