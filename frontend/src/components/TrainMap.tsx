import type { ExpressionSpecification } from 'maplibre-gl'
import 'maplibre-gl/dist/maplibre-gl.css'
import workerUrl from 'maplibre-gl/dist/maplibre-gl-worker.mjs?url'
import { useQuery } from '@tanstack/react-query'
import { useEffect, useMemo, useRef, useState } from 'react'
import Map, {
  Layer,
  NavigationControl,
  Source,
  type MapLayerMouseEvent,
  type MapRef,
} from 'react-map-gl/maplibre'
import type { Train } from '../api/live'
import type { Shapes } from '../api/shapes'
import { DELAY_LEVELS } from '../live/delay'
import { SPAIN, trainsToGeoJson, type Bounds } from '../live/geo'
import { mapStyleQuery, STYLE_URL } from '../live/mapStyle'

const TRAINS_LAYER = 'trains'

const levelColor: ExpressionSpecification = [
  'match',
  ['get', 'level'],
  'on_time',
  DELAY_LEVELS.on_time.color,
  'late',
  DELAY_LEVELS.late.color,
  'very_late',
  DELAY_LEVELS.very_late.color,
  'canceled',
  DELAY_LEVELS.canceled.color,
  DELAY_LEVELS.unknown.color,
]

export interface TrainMapProps {
  trains: Train[]
  /** Track of each line, drawn under the trains; null while loading. */
  shapes: Shapes | null
  /** Area to show; the map moves there when it changes. */
  bounds: Bounds | null
  selected: string | null
  onSelect: (tripId: string | null) => void
}

/**
 * Lines as their track and trains as circles on top: the fill is the delay, the ring is the line colour.
 * Loaded lazily, because MapLibre is most of the bundle.
 */
export default function TrainMap({
  trains,
  shapes,
  bounds,
  selected,
  onSelect,
}: TrainMapProps) {
  const map = useRef<MapRef>(null)
  const [cursor, setCursor] = useState<string>()
  const data = useMemo(() => trainsToGeoJson(trains), [trains])
  const isSelected: ExpressionSpecification = [
    '==',
    ['get', 'tripId'],
    selected ?? '',
  ]

  // Labels in Spanish; if the style cannot be read, the original will do.
  const style = useQuery(mapStyleQuery)

  // The stations may arrive before the map has loaded (see onLoad) or after.
  useEffect(() => {
    if (bounds) map.current?.fitBounds(bounds, { padding: 40, duration: 800 })
  }, [bounds])

  const handleClick = (event: MapLayerMouseEvent) => {
    const tripId = event.features?.[0]?.properties?.tripId as string | undefined
    onSelect(tripId ?? null)
  }

  if (style.isPending) return null

  return (
    <Map
      ref={map}
      initialViewState={{
        bounds: bounds ?? SPAIN,
        fitBoundsOptions: { padding: 40 },
      }}
      mapStyle={style.data ?? STYLE_URL}
      onLoad={(event) => {
        if (bounds) event.target.fitBounds(bounds, { padding: 40, duration: 0 })
      }}
      // MapLibre looks for its worker next to its own module, which is not
      // where Vite serves it from; point it at the file Vite emitted.
      workerUrl={workerUrl}
      interactiveLayerIds={[TRAINS_LAYER]}
      cursor={cursor}
      onMouseEnter={() => setCursor('pointer')}
      onMouseLeave={() => setCursor(undefined)}
      onClick={handleClick}
      style={{ width: '100%', height: '100%' }}
    >
      <NavigationControl showCompass={false} />
      {shapes && (
        <Source id="shapes" type="geojson" data={shapes}>
          <Layer
            id="shapes"
            type="line"
            layout={{ 'line-join': 'round', 'line-cap': 'round' }}
            paint={{
              'line-color': ['coalesce', ['get', 'color'], '#64748b'],
              'line-width': [
                'interpolate',
                ['linear'],
                ['zoom'],
                6,
                1.5,
                12,
                4,
              ],
              'line-opacity': 0.7,
            }}
          />
        </Source>
      )}
      <Source id="trains" type="geojson" data={data}>
        <Layer
          id={TRAINS_LAYER}
          type="circle"
          paint={{
            'circle-color': levelColor,
            // zoom may only be the input of a top-level interpolate.
            'circle-radius': [
              'interpolate',
              ['linear'],
              ['zoom'],
              6,
              ['case', isSelected, 7, 4],
              12,
              ['case', isSelected, 11, 7],
            ],
            'circle-stroke-color': ['get', 'lineColor'],
            'circle-stroke-width': ['case', isSelected, 4, 2],
          }}
        />
      </Source>
    </Map>
  )
}
