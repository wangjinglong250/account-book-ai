import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'

export default defineConfig({
  plugins: [vue()],
  server: {
    proxy: {
      // 开发环境将 /api 请求代理到后端，保证 Cookie 同源
      '/api': {
        target: 'http://localhost:8810',
        changeOrigin: true,
      },
    },
  },
})
