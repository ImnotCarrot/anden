import { describe, expect, it } from 'vitest'
import { inSpanish } from './mapStyle'

describe('inSpanish', () => {
  it('swaps the English names for the Spanish ones in every expression', () => {
    const style = {
      version: 8,
      layers: [
        {
          id: 'place',
          layout: {
            'text-field': [
              'case',
              ['has', 'name:nonlatin'],
              ['concat', ['get', 'name:latin'], ' ', ['get', 'name:nonlatin']],
              ['coalesce', ['get', 'name_en'], ['get', 'name']],
            ],
            'text-font': ['Noto Sans Regular'],
          },
        },
      ],
    }

    expect(inSpanish(style).layers[0]?.layout['text-field']).toEqual([
      'case',
      ['has', 'name:nonlatin'],
      ['concat', ['get', 'name:latin'], ' ', ['get', 'name:nonlatin']],
      ['coalesce', ['get', 'name:es'], ['get', 'name']],
    ])
    expect(inSpanish(style).layers[0]?.layout['text-font']).toEqual([
      'Noto Sans Regular',
    ])
  })
})
