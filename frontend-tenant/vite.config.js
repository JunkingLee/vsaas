import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
import path from 'path'

export default defineConfig({
  plugins: [vue()],
  resolve: { alias: { '@': path.resolve(__dirname, 'src') } },
  server: {
    port: 3100,
    proxy: {
      '/api/auth': { target: 'http://127.0.0.1:8001', changeOrigin: true },
      '/api/device': { target: 'http://127.0.0.1:8002', changeOrigin: true },
      '/api/channel': { target: 'http://127.0.0.1:8002', changeOrigin: true },
      '/api/media': { target: 'http://127.0.0.1:8003', changeOrigin: true },
      '/api/record': { target: 'http://127.0.0.1:8005', changeOrigin: true },
      '/api/alarm': { target: 'http://127.0.0.1:8006', changeOrigin: true },
      '/api/billing': { target: 'http://127.0.0.1:8007', changeOrigin: true },
      '/api/user': { target: 'http://127.0.0.1:8008', changeOrigin: true }
    }
  }
})
