import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
import Components from 'unplugin-vue-components/vite'
import { ElementPlusResolver } from 'unplugin-vue-components/resolvers'
import { resolve } from 'path'
import { existsSync, readdirSync, mkdirSync, writeFileSync } from 'node:fs'

const buildId = new Date().toISOString().replace(/[^0-9]/g, '')
const componentsDir = resolve(__dirname, 'node_modules/element-plus/es/components')
const componentStyles = readdirSync(componentsDir)
  .filter(name => existsSync(resolve(componentsDir, name, 'style/css.mjs')))
  .map(name => `element-plus/es/components/${name}/style/css`)

export default defineConfig({
  plugins: [
    vue(),
    {
      name: 'private-source-maps',
      apply: 'build',
      enforce: 'post',
      generateBundle(_, bundle) {
        for (const [name, asset] of Object.entries(bundle)) {
          if (asset.type !== 'asset' || !name.endsWith('.map')) continue
          const directory = resolve(__dirname, '../private-sourcemaps', buildId)
          mkdirSync(directory, { recursive: true })
          writeFileSync(resolve(directory, name.split('/').pop()!), asset.source)
          delete bundle[name]
        }
      }
    },
    Components({
      dirs: [],
      dts: false,
      resolvers: [ElementPlusResolver()]
    })
  ],
  // 静态扫描看不到按需注入的样式入口，提前预构建以免首次导航时刷新页面。
  optimizeDeps: {
    include: ['element-plus/es', ...componentStyles]
  },
  resolve: {
    alias: {
      '@': resolve(__dirname, 'src')
    }
  },
  define: {
    // 为 sockjs-client 提供 global polyfill
    'import.meta.env.VITE_BUILD_ID': JSON.stringify(buildId),
    global: 'globalThis'
  },
  build: {
    sourcemap: 'hidden',
    rollupOptions: {
      output: {
        manualChunks(id) {
          if (id.includes('/node_modules/zrender/')) return 'chart-renderer'
          if (id.includes('/node_modules/@element-plus/icons-vue/')) return 'ui-icons'
        }
      }
    }
  },
  server: {
    port: 9001,
    open: true,
    proxy: {
      '/ws': {
        target: 'http://localhost:8080',
        changeOrigin: true,
        ws: true
      },
      '/api': {
        target: 'http://localhost:8080',
        changeOrigin: true
      },
      '/uploads': {
        target: 'http://localhost:8080',
        changeOrigin: true
      }
    }
  },
  css: {
    preprocessorOptions: {
      scss: {
        api: 'modern-compiler',
        additionalData: `@use "@/assets/styles/variables.scss" as *;`
      }
    }
  }
})
