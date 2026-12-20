import { fileURLToPath, URL } from 'node:url'
import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
import tailwindcss from '@tailwindcss/vite'
export default defineConfig({
  plugins: [vue(), tailwindcss()],
  cacheDir: 'node_modules/.vite-admin',
  resolve: {
    alias: { '@': fileURLToPath(new URL('./src', import.meta.url)) }
  },
  server: {
    port: 5173,
    strictPort: true,
    proxy: {
      '/api/mokky': {
        target: 'https://a5687b208ca7ac57.mokky.dev',
        changeOrigin: true,
        secure: true,
        rewrite: (path) => path.replace(/^\/api\/mokky/, '')
      },
      '/api': {
        target: 'http://localhost:8085',
        changeOrigin: true,
        secure: false,
        ws: true
      },
      
    },
  },
});
