import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

// "npm run build" gera as telas dentro do backend (src/main/resources/static),
// e o Spring Boot entrega tudo em http://localhost:8080.
// "npm run dev" abre o React em http://localhost:5173 e repassa /api e /uploads para o Spring Boot.
export default defineConfig({
  plugins: [react()],
  publicDir: false,
  build: { outDir: '../backend/src/main/resources/static', emptyOutDir: true },
  server: {
    port: 5173,
    proxy: {
      '/api': 'http://localhost:8080',
      '/uploads': 'http://localhost:8080',
    },
  },
});
