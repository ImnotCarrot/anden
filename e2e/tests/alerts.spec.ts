import { expect, test } from './test.ts'

test('shows the alerts of Madrid as Renfe publishes them', async ({ page }) => {
  await page.goto('/incidencias')

  await expect(page.getByRole('heading', { level: 1 })).toHaveText(
    'Incidencias',
  )
  // Text as published, label included (D-018).
  await expect(
    page.getByText(
      '#MadC4b Por un reajuste en el servicio, el próximo tren con origen Colmenar Viejo',
    ),
  ).toBeVisible()
})
