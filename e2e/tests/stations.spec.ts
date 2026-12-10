import { expect, test } from './test.ts'

test('finds a station without accents and opens its board', async ({
  page,
}) => {
  await page.goto('/estaciones')

  await page.getByLabel('Buscar estación').fill('atocha')
  const list = page.getByRole('list', { name: 'Estaciones' })
  await list.getByRole('link', { name: 'Madrid-Atocha Cercanías' }).click()

  await expect(page).toHaveURL('/estaciones/18000')
  await expect(page.getByRole('heading', { level: 1 })).toHaveText(
    'Madrid-Atocha Cercanías',
  )
  // The departures depend on the backend clock, which runs on from the
  // recording; Atocha always has trains in the next three hours.
  const board = page.getByRole('table', { name: 'Próximas salidas' })
  await expect(board.getByRole('columnheader')).toHaveText([
    'Hora',
    'Línea',
    'Destino',
    'Estado',
  ])
  await expect(board.getByRole('row').nth(1)).toBeVisible()
  await expect(
    page.getByText('Las horas estimadas son orientativas'),
  ).toBeVisible()
})

test('shows the alerts of the lines that stop at the station', async ({
  page,
}) => {
  await page.goto('/estaciones/18000')

  const alerts = page.getByRole('region', { name: 'Incidencias' })
  await expect(alerts.getByRole('article').first()).toBeVisible()
})

test('lists the stations of another núcleo', async ({ page }) => {
  await page.goto('/estaciones?nucleo=51')

  await page.getByLabel('Buscar estación').fill('sants')
  await expect(
    page.getByRole('list', { name: 'Estaciones' }).getByRole('link').first(),
  ).toContainText('Sants')
})

test('explains an unknown station', async ({ page }) => {
  await page.goto('/estaciones/nope')

  await expect(page.getByRole('heading', { level: 1 })).toHaveText(
    'Estación desconocida',
  )
})
