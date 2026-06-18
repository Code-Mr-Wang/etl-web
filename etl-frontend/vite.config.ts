import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';
import { resolve } from 'node:path';

// 后端实际端口(见 application.yml: server.port=9095)
const BACKEND = 'http://localhost:9095';

// https://vitejs.dev/config/
export default defineConfig({
  plugins: [react()],
  resolve: {
    alias: {
      '@': resolve(__dirname, 'src'),
    },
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
    // 关键:不要清空目标目录,避免误删 favicon.svg 等需要保留的文件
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
