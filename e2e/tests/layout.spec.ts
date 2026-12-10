import { expect, test } from './test.ts'

test('credits Renfe on every page and moves between sections', async ({
  page,
}) => {
  await page.goto('/')
  const footer = page.getByRole('contentinfo')
  await expect(footer).toContainText('Origen de los datos: Renfe Operadora')
  await expect(footer).toContainText('sin relación con Renfe')

  const nav = page.getByRole('navigation')
  await nav.getByRole('link', { name: 'Incidencias' }).click()
  await expect(page).toHaveURL(/\/incidencias/)
  await nav.getByRole('link', { name: 'Estaciones' }).click()
  await expect(page).toHaveURL(/\/estaciones/)
  await nav.getByRole('link', { name: 'Acerca de' }).click()
  await expect(page).toHaveURL('/acerca')
  await expect(footer).toBeVisible()
})
