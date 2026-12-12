/** The núcleo in the URL does not exist: say so and offer Madrid instead. */
export function UnknownNucleo({
  nucleo,
  onReset,
}: {
  nucleo: string
  onReset: () => void
}) {
  return (
    <p role="alert">
      No existe el núcleo «{nucleo}».{' '}
      <button type="button" className="underline" onClick={onReset}>
        Ver Madrid
      </button>
    </p>
  )
}
