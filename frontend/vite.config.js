import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'

// While developing, forward /api calls to the Java server on port 8080.
export default defineConfig({
  plugins: [react()],
  server: { proxy: { '/api': 'http://localhost:8080' } },
})
