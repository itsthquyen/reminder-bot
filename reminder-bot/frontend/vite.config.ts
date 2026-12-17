import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'

// Dashboard được phục vụ ở /app/ bởi Spring Boot.
// `npm run build` ghi thẳng vào target/classes/static/app (Maven chạy lệnh này khi build).
// `npm run dev`: chạy giao diện ở cổng 5173, gọi API qua proxy tới bot đang chạy ở 8080.
export default defineConfig({
  base: '/app/',
  plugins: [react()],
  build: {
    outDir: '../target/classes/static/app',
    emptyOutDir: true,
  },
  server: {
    port: 5173,
    proxy: { '/api': 'http://localhost:8080' },
  },
})
