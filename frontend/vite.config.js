import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'

// 后端地址：默认 http://localhost:8080。
// 如果本机 8080 被别的程序占用，可以临时换一个端口：
//   VITE_API_TARGET=http://localhost:8081 npm run dev
const apiTarget = process.env.VITE_API_TARGET || 'http://localhost:8080'

// https://vitejs.dev/config/
export default defineConfig({
  plugins: [vue()],
  server: {
    port: 3000,
    proxy: {
      // 开发环境把 /restCase2 代理到后端，前端就不用处理跨域和 cookie 了
      '/restCase2': {
        target: apiTarget,
        changeOrigin: true
      }
    }
  }
})
