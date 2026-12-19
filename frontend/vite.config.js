import { defineConfig, loadEnv } from 'vite'
import vue from '@vitejs/plugin-vue'

// https://vite.dev/config/
export default defineConfig(({ mode }) => {
  const env = loadEnv(mode, process.cwd(), '')

  return {
    plugins: [vue()],
    server: {
      host: '127.0.0.1',
      strictPort: true,
      port: Number(env.FRONTEND_PORT || 5174),
      proxy: {
        // 前端统一请求 /api，代理转发到可配置的 Spring Boot 地址
        '/api': {
          target: env.VITE_API_PROXY_TARGET || 'http://127.0.0.1:8083',
          changeOrigin: true,
        },
      },
    },
  }
})
