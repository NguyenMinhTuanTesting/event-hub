import react from '@vitejs/plugin-react'
import { defineConfig, loadEnv } from 'vite'

export default defineConfig(({ mode }) => {
  // Đổi địa chỉ backend khi cổng 8080 đang bận: đặt VITE_PROXY_TARGET trong .env.local
  const target = loadEnv(mode, process.cwd()).VITE_PROXY_TARGET || 'http://localhost:8080'
  const proxy = { '/api': target, '/files': target }
  return {
    plugins: [react()],
    server: { port: 5173, proxy },
    // Cho phép mở bản build qua Cloudflare Tunnel khi demo
    preview: { port: 5173, proxy, allowedHosts: ['.trycloudflare.com'] },
  }
})
