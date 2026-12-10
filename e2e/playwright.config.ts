import { defineConfig, devices } from '@playwright/test'

// Everything runs in Docker (infra/docker-compose.e2e.yml): the backend replays
// the Renfe feeds recorded on 2026-12-10 at 10:27 (Madrid), and the web is the
// production image (Caddy), which serves the build and forwards /api (D-031).
const CI = !!process.env.CI

export default defineConfig({
  testDir: 'tests',
  globalSetup: './tests/global-setup.ts',
  fullyParallel: true,
  forbidOnly: CI,
  retries: CI ? 1 : 0,
  reporter: CI ? [['github'], ['html', { open: 'never' }]] : 'list',
  use: {
    baseURL: 'http://localhost:8088',
    locale: 'es-ES',
    timezoneId: 'Europe/Madrid',
    trace: 'retain-on-failure',
  },
  projects: [
    { name: 'desktop', use: { ...devices['Desktop Chrome'] } },
    { name: 'mobile', use: { ...devices['Pixel 7'] } },
  ],
})
