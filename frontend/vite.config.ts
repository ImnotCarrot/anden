/// <reference types="vitest/config" />
import tailwindcss from '@tailwindcss/vite'
import react from '@vitejs/plugin-react'
import { defineConfig } from 'vite'

// The backend runs on :8080 (cd backend && ./mvnw spring-boot:run).
// Proxying /api keeps the browser on one origin, as it will be in production.
export default defineConfig({
  plugins: [react(), tailwindcss()],
  build: {
    // MapLibre alone is ~1.1 MB; it is already split off and loaded with the map.
    chunkSizeWarningLimit: 1200,
  },
  server: {
    proxy: {
      '/api': 'http://localhost:8080',
      '/actuator': 'http://localhost:8080',
    },
  },
  test: {
    environment: 'jsdom',
    setupFiles: ['./src/test/polyfills.ts', './src/test/setup.ts'],
    css: false,
    coverage: {
      provider: 'v8',
      include: ['src/**/*.{ts,tsx}'],
      // TrainMap needs WebGL, which jsdom lacks: the E2E tests cover it (#9).
      exclude: [
        'src/main.tsx',
        'src/components/TrainMap.tsx',
        'src/test/**',
        'src/**/*.test.{ts,tsx}',
      ],
    },
  },
})
