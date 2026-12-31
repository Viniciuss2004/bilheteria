import react from '@vitejs/plugin-react'
import { defineConfig } from 'vitest/config'

// Em produção a API serve o front-end, então tudo fica na mesma origem e não precisa de CORS.
// No desenvolvimento o Vite roda na porta 5173 e repassa para a API na 8080 o que não é tela.
const api = 'http://localhost:8080'

export default defineConfig({
  plugins: [react()],
  server: {
    proxy: {
      '/api': api,
      '/swagger-ui': api,
      '/v3/api-docs': api,
      '/actuator': api,
    },
  },
  test: {
    environment: 'jsdom',
    setupFiles: ['./src/teste/setup.ts'],
  },
})
