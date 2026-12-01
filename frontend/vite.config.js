import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
import AutoImport from 'unplugin-auto-import/vite'
import Components from 'unplugin-vue-components/vite'
import { ElementPlusResolver } from 'unplugin-vue-components/resolvers'

// 开发环境：各微服务端口不同，由 Vite 按路径转发；生产环境由 Nginx 同源反代
const svc = (port) => ({ target: `http://127.0.0.1:${port}`, changeOrigin: true })

export default defineConfig({
  plugins: [
    vue(),
    AutoImport({ resolvers: [ElementPlusResolver()], dts: false }),
    Components({ resolvers: [ElementPlusResolver({ importStyle: 'css' })], dts: false })
  ],
  build: {
    chunkSizeWarningLimit: 900,
    rollupOptions: {
      output: {
        manualChunks: {
          vendor: ['vue', 'vue-router', 'pinia', 'axios'],
          player: ['mpegts.js']
        }
      }
    }
  },
  server: {
    port: 3000,
    proxy: {
      '/api/auth': svc(8001),
      '/api/device': svc(8002),
      '/api/channel': svc(8002),
      '/api/gb28181': svc(8002),
      '/api/media': svc(8003),
      '/api/tenant': svc(8004),
      '/api/record': svc(8005),
      '/api/alarm': svc(8006),
      '/api/billing': svc(8007),
      '/api/user': svc(8008),
      '/api/role': svc(8008),
      '/api/menu': svc(8008),
      '/api/org': svc(8008),
      '/ws': { target: 'ws://127.0.0.1:8006', ws: true },
      '/live': svc(8080)
    }
  }
})
