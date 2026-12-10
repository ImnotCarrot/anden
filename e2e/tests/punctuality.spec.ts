import { expect, test } from './test.ts'

// The backend starts at the moment of the recording, with no earlier days to
// aggregate: the page has to say so instead of showing empty charts.
test('says there is no punctuality history yet', async ({ page }) => {
  await page.goto('/')
  await page
    .getByRole('navigation')
    .getByRole('link', { name: 'Puntualidad' })
    .click()

  await expect(page.getByRole('heading', { level: 1 })).toHaveText(
    'Puntualidad',
  )
  await expect(page.getByRole('status')).toHaveText(
    /^Todavía no hay datos de puntualidad\./,
  )
  await expect(
    page.getByRole('heading', { name: 'Cómo lo calculo' }),
  ).toBeVisible()

  await page.getByRole('button', { name: '7 días' }).click()
  await expect(page).toHaveURL('/puntualidad?dias=7')
  await expect(page.getByRole('status')).toHaveText(
    /^Todavía no hay datos de puntualidad\./,
  )
})
