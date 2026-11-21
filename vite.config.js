import {defineConfig} from 'vite'
import react from '@vitejs/plugin-react'

// В режиме разработки фронт работает на :5173, а запросы /api и /uploads уходят на backend :4000
const backend = {target: 'http://localhost:4000', changeOrigin: true}

export default defineConfig({
  plugins: [react()],
  server: {
    proxy: {'/api': backend, '/uploads': backend},
    // разрешить открывать dev-сервер через временные туннели
    allowedHosts: ['.trycloudflare.com', '.ngrok-free.app', '.ngrok-free.dev', '.loca.lt'],
  },
})
