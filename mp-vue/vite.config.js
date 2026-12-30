import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
import { resolve } from 'path'
import AutoImport from 'unplugin-auto-import/vite'
import Components from 'unplugin-vue-components/vite'
import { ElementPlusResolver } from 'unplugin-vue-components/resolvers'

// https://vitejs.dev/config/
// 认证已合并到 mp-system（8082）。容器内联调时用 VITE_PROXY_TARGET 指向 system 服务。
const apiTarget = process.env.VITE_PROXY_TARGET || 'http://localhost:8082'

export default defineConfig({
  define: {
    global: 'globalThis'
  },
  plugins: [
    vue(),
    AutoImport({
      imports: ['vue', 'vue-router', 'pinia'],
      resolvers: [ElementPlusResolver()],
      dts: 'src/auto-imports.d.ts'
    }),
    Components({
      resolvers: [ElementPlusResolver()],
      dts: 'src/components.d.ts'
    })
  ],
  resolve: {
    alias: {
      '@': resolve(__dirname, 'src')
    }
  },
  server: {
    port: 3001,
    host: true,
    open: false,
    proxy: {
      // 头像静态文件（后端只读映射 /uploads/avatar/**）
      '/uploads/avatar': {
        target: apiTarget,
        changeOrigin: true
      },
      // 系统管理服务 (必须在 /api 之前，因为匹配更具体的路径)
      '/api/system': {
        target: apiTarget,
        changeOrigin: true,
        rewrite: (path) => path.replace(/^\/api/, '')
      },
      // 认证服务
      '/api/auth': {
        target: apiTarget,
        changeOrigin: true,
        rewrite: (path) => path.replace(/^\/api/, '')
      },
      // 其他 API 默认路由到认证服务
      '/api': {
        target: apiTarget,
        changeOrigin: true,
        rewrite: (path) => path.replace(/^\/api/, '')
      },
      // WebSocket / SockJS 连接（后端 STOMP 端点为 /ws）
      '/ws': {
        target: apiTarget,
        changeOrigin: true,
        ws: true
      }
    },
    hmr: {
      overlay: true
    }
  },
  build: {
    rollupOptions: {
      output: {
        manualChunks: {
          'vendor-vue': ['vue', 'vue-router', 'pinia'],
          'vendor-utils': ['axios', 'dayjs', 'lodash-es']
        },
        entryFileNames: 'assets/[name].[hash].js',
        chunkFileNames: 'assets/[name].[hash].js',
        assetFileNames: 'assets/[name].[hash].[ext]'
      }
    },
    chunkSizeWarningLimit: 1500,
    esbuild: {
      pure: ['console.log', 'console.info', 'console.debug'],
      drop: ['debugger']
    },
    target: 'es2020',
    cssCodeSplit: true,
    assetsInlineLimit: 4096
  },
  optimizeDeps: {
    include: [
      'vue',
      'vue-router',
      'pinia',
      'axios',
      'element-plus',
      'echarts'
    ]
  },
  css: {
    preprocessorOptions: {
      scss: {
        additionalData: `@use "@/styles/variables.scss" as *;`
      }
    }
  }
})
