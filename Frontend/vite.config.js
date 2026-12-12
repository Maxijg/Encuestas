import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'

// https://vite.dev/config/
export default defineConfig({
  plugins: [react()],
  // Puerto fijo: el backend (CORS) y el OAuth client de Google tienen registrado http://localhost:5175.
  server: { port: 5175, strictPort: true },
})
