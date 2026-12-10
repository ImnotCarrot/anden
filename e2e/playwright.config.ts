import { defineConfig, devices } from '@playwright/test'

// The backend runs in Docker (infra/docker-compose.e2e.yml) and replays the
// Renfe feeds recorded on 2026-12-10 at 10:27 (Madrid). Playwright serves the
// built frontend with `vite preview`, which proxies /api to :8080 like `npm run dev`.
const CI = !!process.env.CI

export default defineConfig({
  testDir: 'tests',
  globalSetup: './tests/global-setup.ts',
  fullyParallel: true,
  forbidOnly: CI,
  retries: CI ? 1 : 0,
  reporter: CI ? [['github'], ['html', { open: 'never' }]] : 'list',
  use: {
    baseURL: 'http://localhost:4173',
    locale: 'es-ES',
    timezoneId: 'Europe/Madrid',
    trace: 'retain-on-failure',
  },
  projects: [
    { name: 'desktop', use: { ...devices['Desktop Chrome'] } },
    { name: 'mobile', use: { ...devices['Pixel 7'] } },
  ],
  webServer: {
    command:
      'npm --prefix ../frontend run build && npm --prefix ../frontend run preview -- --port 4173 --strictPort',
    url: 'http://localhost:4173',
    reuseExistingServer: !CI,
    timeout: 180_000,
  },
})
