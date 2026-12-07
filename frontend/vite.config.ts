import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

// In dev, the backend runs on :8080 (override with BACKEND_URL). Proxying keeps the browser on one origin, so there's no
// CORS setup, and `ws: true` forwards the WebSocket upgrade for subscriptions.
const backend = process.env.BACKEND_URL ?? 'http://localhost:8080';

export default defineConfig({
  plugins: [react()],
  server: {
    port: 5173,
    proxy: {
      '/graphql': { target: backend, ws: true },
      '/api': { target: backend },
    },
  },
});
