import { expect, test } from './test.ts'

// Facts of the recording (2026-12-10, 10:27 in Madrid): 94 trains in Madrid,
// positions read at 10:27:23.

test('shows the trains of Madrid on the map', async ({ page }) => {
  await page.goto('/')

  await expect(page.getByRole('status')).toHaveText(
    '94 trenes · posiciones de las 10:27:23',
  )
  await expect(page.getByLabel('Núcleo')).toHaveValue('10')
  // MapLibre has drawn: WebGL works and the lazy chunk and its worker loaded.
  await expect(page.locator('canvas.maplibregl-canvas')).toBeVisible()
  await expect(page.getByText('Cargando el mapa…')).toBeHidden()
})

test('changes núcleo and keeps it in the URL', async ({ page }) => {
  await page.goto('/')
  await expect(page.getByRole('status')).toContainText('94 trenes')

  await page
    .getByLabel('Núcleo')
    .selectOption({ label: 'Rodalies de Catalunya' })

  await expect(page).toHaveURL(/\?nucleo=51$/)
  await expect(page.getByRole('status')).not.toContainText('94 trenes')
  await expect(page.getByRole('status')).toContainText(
    /\d+ trenes · posiciones/,
  )

  await page.goBack()
  await expect(page.getByLabel('Núcleo')).toHaveValue('10')
})

test('opens a train from the URL and goes to the station it has left', async ({
  page,
}) => {
  await page.goto('/?nucleo=10&tren=1043J20034C3')

  const panel = page.getByRole('complementary', { name: 'Tren seleccionado' })
  await expect(panel.getByRole('heading')).toContainText('a Aranjuez')
  await expect(panel.getByRole('heading')).toContainText('C3')
  await expect(panel).toContainText('C3-20034')
  await expect(panel).toContainText('23 min tarde')
  // Renfe's IN_TRANSIT_TO: the train has just left Sol (docs/DATA_SOURCES.md).
  await expect(panel).toContainText('Ha salido deSol')

  await panel.getByRole('link', { name: 'Sol' }).click()

  await expect(page).toHaveURL(/\/estaciones\/\w+$/)
  await expect(page.getByRole('heading', { level: 1 })).toHaveText('Sol')
})

test('closes the train panel', async ({ page }) => {
  await page.goto('/?nucleo=10&tren=1043J20034C3')
  const panel = page.getByRole('complementary', { name: 'Tren seleccionado' })
  await expect(panel).toBeVisible()

  await panel.getByRole('button', { name: 'Cerrar' }).click()

  await expect(panel).toBeHidden()
  await expect(page).toHaveURL(/\?nucleo=10$/)
})

test('a click on the map away from the trains clears the selection', async ({
  page,
}) => {
  await page.goto('/?nucleo=10&tren=1043J20034C3')
  const panel = page.getByRole('complementary', { name: 'Tren seleccionado' })
  await expect(panel).toBeVisible()
  const map = page.locator('canvas.maplibregl-canvas')
  await expect(map).toBeVisible()

  // Bottom-left corner: Madrid's network is fitted to the middle of the map.
  const box = await map.boundingBox()
  await map.click({ position: { x: 20, y: (box?.height ?? 100) - 20 } })

  await expect(panel).toBeHidden()
  await expect(page).toHaveURL(/\?nucleo=10$/)
})
