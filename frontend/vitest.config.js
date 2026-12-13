import { defineConfig } from 'vitest/config';

export default defineConfig({
  test: {
    environment: 'jsdom',
    setupFiles: ['./src/test/setup.js'],
    clearMocks: true,
    restoreMocks: true,
    coverage: {
      provider: 'v8',
      reporter: ['text', 'html'],
      include: [
        'src/features/auth/**/*.js',
        'src/features/marketdata/**/*.js',
        'src/features/notifications/**/*.js',
        'src/features/papertrading/**/*.js',
        'src/services/api/**/*.js',
        'src/services/websocket/**/*.js',
      ],
    },
  },
});
