import { defineConfig } from 'vitest/config';
import react from '@vitejs/plugin-react';
import { resolve } from 'node:path';

// 后端实际端口(见 application.yml: server.port=9095)
const BACKEND = 'http://localhost:9095';

// https://vitejs.dev/config/
// https://vitest.dev/config/
export default defineConfig({
  plugins: [react()],
  resolve: {
    alias: {
      '@': resolve(__dirname, 'src'),
    },
  },
  test: {
    globals: true,
    environment: 'jsdom',
    setupFiles: ['./src/test/setup.ts'],
    include: ['src/**/*.{test,spec}.{ts,tsx}'],
  },
  server: {
    port: 5173,
    // 开发期把后端 API / WebSocket 反代到 Spring Boot,前后端跨端口
    proxy: {
      '/api': { target: BACKEND, changeOrigin: true },
      '/ws': { target: BACKEND.replace('http', 'ws'), ws: true, changeOrigin: true },
    },
  },
  build: {
    // 产物落到 Spring Boot 静态资源目录,直接打进 jar
    outDir: '../etl-webapp/src/main/resources/static',
    // 每次构建前清空目标目录；public/ 中的文件(favicon.svg 等)会在之后被重新复制,
    // 因此不会丢失。若不清空，则旧构建的残留文件会堆积在 static/ 中。
    emptyOutDir: true,
    sourcemap: true,
    rollupOptions: {
      output: {
        // 拆分 vendor chunk,利于浏览器缓存与首屏
        manualChunks: {
          'react-vendor': ['react', 'react-dom'],
          'reactflow-vendor': ['reactflow'],
          'router-vendor': ['react-router-dom'],
        },
      },
    },
  },
});
