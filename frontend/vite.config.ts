/// <reference types="vitest" />
import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';
import path from 'node:path';

export default defineConfig({
  plugins: [react()],
  resolve: {
    alias: { '@': path.resolve(__dirname, 'src') },
  },
  server: {
    port: 5173,
    proxy: {
      '/auth':    { target: 'http://localhost:8080', changeOrigin: false },
      '/questions': { target: 'http://localhost:8080', changeOrigin: false },
      '/review-sets': { target: 'http://localhost:8080', changeOrigin: false },
      '/attempts': { target: 'http://localhost:8080', changeOrigin: false },
    },
  },
  test: {
    globals: true,
    environment: 'jsdom',
    setupFiles: ['./src/test-setup.ts'],
  },
});
