import { fileURLToPath, URL } from 'node:url'
import tailwindcss from '@tailwindcss/vite';
import { defineConfig, loadEnv } from 'vite'
import vue from '@vitejs/plugin-vue'
import vueDevTools from 'vite-plugin-vue-devtools'

// https://vite.dev/config/
export default defineConfig(({ mode }) => {
  // Only VITE_* variables are exposed to the browser bundle.
  const viteEnv = loadEnv(mode, process.cwd(), 'VITE_')

  return {
    plugins: [
      vue(),
      vueDevTools(),
      tailwindcss()
    ],
    define: {
      __VITE_ENV__: JSON.stringify(viteEnv),
    },
    server: {
      // The app calls the backend on the same origin under /api; in development
      // forward those calls to the local Spring Boot server (Vercel does this in production).
      proxy: {
        '/api': {
          target: 'http://localhost:8080',
          changeOrigin: true,
        },
      }
    },
    resolve: {
      alias: {
        '@': fileURLToPath(new URL('./src', import.meta.url))
      },
    },
  }
})
