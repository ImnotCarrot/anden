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
import type { Stop } from '../api/stops'
import { DELAY_LEVELS } from '../live/delay'
import {
  sameBounds,
  SPAIN,
  stopsToGeoJson,
  trainsToGeoJson,
  type Bounds,
} from '../live/geo'
import { mapStyleQuery, STYLE_URL } from '../live/mapStyle'
import { TRAIN_ICON_PIXEL_RATIO, trainIcon } from '../live/trainIcon'
import { useGlidingTrains } from '../live/useGlidingTrains'

const TRAINS_LAYER = 'trains'
const PADDING = 48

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
  /** Stations, shown from close up; null while loading. */
  stops: Stop[] | null
  /** Area of the núcleo; the map moves there only when it is a different area. */
  bounds: Bounds | null
  selected: string | null
  onSelect: (tripId: string | null) => void
}

/**
 * Lines as their track, stations from close up, and each train as a small
 * train on a disc: the disc is the delay and its ring the line colour. Between
 * updates the trains glide to their new position. Loaded lazily, because
 * MapLibre is most of the bundle.
 */
export default function TrainMap({
  trains,
  shapes,
  stops,
  bounds,
  selected,
  onSelect,
}: TrainMapProps) {
  const map = useRef<MapRef>(null)
  const fitted = useRef<Bounds | null>(null)
  const [cursor, setCursor] = useState<string>()
  const [iconsReady, setIconsReady] = useState(false)
  const shown = useGlidingTrains(trains)
  const data = useMemo(() => trainsToGeoJson(shown), [shown])
  const stations = useMemo(() => stopsToGeoJson(stops ?? []), [stops])
  const isSelected: ExpressionSpecification = [
    '==',
    ['get', 'tripId'],
    selected ?? '',
  ]

  // Labels in Spanish; if the style cannot be read, the original will do.
  const style = useQuery(mapStyleQuery)
  const hasFonts = Boolean(style.data?.glyphs)

  // Only move when the area changes (another núcleo), never because the
  // trains were updated: whoever is looking at the map keeps their zoom.
  // The stations may also arrive before the map has loaded (see onLoad).
  const fit = (target: Bounds | null, duration: number) => {
    const current = map.current
    if (!target || !current || sameBounds(target, fitted.current)) return
    fitted.current = target
    current.fitBounds(target, { padding: PADDING, duration })
  }
  useEffect(() => fit(bounds, 800))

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
        fitBoundsOptions: { padding: PADDING },
      }}
      mapStyle={style.data ?? STYLE_URL}
      onLoad={(event) => {
        for (const [name, color] of [
          ['train-light', '#ffffff'],
          ['train-dark', '#0f172a'],
        ] as const) {
          const icon = trainIcon(color)
          if (icon && !event.target.hasImage(name)) {
            event.target.addImage(name, icon, {
              pixelRatio: TRAIN_ICON_PIXEL_RATIO,
            })
          }
        }
        setIconsReady(true)
        fit(bounds, 0)
      }}
      // MapLibre looks for its worker next to its own module, which is not
      // where Vite serves it from; point it at the file Vite emitted.
      workerUrl={workerUrl}
      dragRotate={false}
      touchPitch={false}
      interactiveLayerIds={[TRAINS_LAYER]}
      cursor={cursor}
      onMouseEnter={() => setCursor('pointer')}
      onMouseLeave={() => setCursor(undefined)}
      onClick={handleClick}
      style={{ width: '100%', height: '100%' }}
    >
      <NavigationControl showCompass={false} position="bottom-right" />
      {shapes && (
        <Source id="shapes" type="geojson" data={shapes}>
          {/* A white casing under each line, so it reads as track. */}
          <Layer
            id="shapes-casing"
            type="line"
            layout={{ 'line-join': 'round', 'line-cap': 'round' }}
            paint={{
              'line-color': '#ffffff',
              'line-width': ['interpolate', ['linear'], ['zoom'], 6, 3, 12, 8],
            }}
          />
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
                4.5,
              ],
              'line-opacity': 0.85,
            }}
          />
        </Source>
      )}
      <Source id="stations" type="geojson" data={stations}>
        <Layer
          id="stations"
          type="circle"
          minzoom={10.5}
          paint={{
            'circle-color': '#ffffff',
            'circle-radius': [
              'interpolate',
              ['linear'],
              ['zoom'],
              11,
              3,
              15,
              6,
            ],
            'circle-stroke-color': '#475569',
            'circle-stroke-width': 1.5,
          }}
        />
        {hasFonts && (
          <Layer
            id="station-names"
            type="symbol"
            minzoom={12.5}
            layout={{
              'text-field': ['get', 'name'],
              'text-font': ['Noto Sans Regular'],
              'text-size': 12,
              'text-anchor': 'top',
              'text-offset': [0, 0.8],
              'text-optional': true,
            }}
            paint={{
              'text-color': '#334155',
              'text-halo-color': '#ffffff',
              'text-halo-width': 1.5,
            }}
          />
        )}
      </Source>
      <Source id="trains" type="geojson" data={data}>
        <Layer
          id="train-halo"
          type="circle"
          filter={isSelected}
          paint={{
            'circle-color': ['get', 'lineColor'],
            'circle-opacity': 0.3,
            'circle-radius': [
              'interpolate',
              ['linear'],
              ['zoom'],
              6,
              16,
              12,
              24,
            ],
            'circle-blur': 0.4,
          }}
        />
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
              ['case', isSelected, 10, 7.5],
              9,
              ['case', isSelected, 11, 8.5],
              12,
              ['case', isSelected, 15, 12],
            ],
            'circle-stroke-color': ['get', 'lineColor'],
            'circle-stroke-width': ['case', isSelected, 3.5, 2.5],
          }}
        />
        {iconsReady && (
          <Layer
            id="train-icons"
            type="symbol"
            layout={{
              // Dark on amber, where white would not read.
              'icon-image': [
                'case',
                ['==', ['get', 'level'], 'late'],
                'train-dark',
                'train-light',
              ],
              'icon-size': [
                'interpolate',
                ['linear'],
                ['zoom'],
                6,
                ['case', isSelected, 0.8, 0.62],
                9,
                ['case', isSelected, 0.9, 0.75],
                12,
                ['case', isSelected, 1.15, 1],
              ],
              'icon-allow-overlap': true,
              'icon-ignore-placement': true,
            }}
          />
        )}
      </Source>
    </Map>
  )
}
