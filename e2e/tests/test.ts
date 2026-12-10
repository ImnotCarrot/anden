import { test as base, expect } from '@playwright/test'

/** Background with no layers: no tiles, no fonts, nothing from the network. */
const BLANK_STYLE = {
  version: 8,
  sources: {},
  layers: [
    {
      id: 'background',
      type: 'background',
      paint: { 'background-color': '#f1f5f9' },
    },
  ],
}

/**
 * Like the unit tests, nothing leaves the machine: the map style gets a blank
 * stand-in and any other outside request fails the page load instead of
 * reaching OpenFreeMap or Renfe.
 */
export const test = base.extend({
  context: async ({ context }, use) => {
    await context.route(/^https?:\/\/(?!localhost[:/])/, (route) =>
      route.request().url().startsWith('https://tiles.openfreemap.org/styles/')
        ? route.fulfill({ json: BLANK_STYLE })
        : route.abort('blockedbyclient'),
    )
    await use(context)
  },
})

export { expect }
