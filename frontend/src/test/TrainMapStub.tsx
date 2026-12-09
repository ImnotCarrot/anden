import type { TrainMapProps } from '../components/TrainMap'

/** jsdom has no WebGL: the tests see the map as a list of trains. */
export default function TrainMapStub({
  trains,
  bounds,
  onSelect,
}: TrainMapProps) {
  return (
    <div data-testid="map" data-bounds={JSON.stringify(bounds)}>
      {trains.map((t) => (
        <button key={t.tripId} type="button" onClick={() => onSelect(t.tripId)}>
          {t.vehicle.label}
        </button>
      ))}
    </div>
  )
}
