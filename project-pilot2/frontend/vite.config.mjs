import { defineConfig, loadEnv } from 'vite'
import vue from '@vitejs/plugin-vue'
import { resolve, dirname } from 'path'
import { fileURLToPath } from 'url'

const __dirname = dirname(fileURLToPath(import.meta.url))

const escapeRegExp = value => value.replace(/[.*+?^${}()|[\]\\]/g, '\\$&')

const createDefineValues = (mode, env) => ({
  'process.env.NODE_ENV': JSON.stringify(mode),
  'import.meta.env.MODE': JSON.stringify(mode),
  'import.meta.env.BASE_URL': JSON.stringify(env.BASE_URL || '/'),
  'import.meta.env.DEV': mode === 'production' ? 'false' : 'true',
  'import.meta.env.PROD': mode === 'production' ? 'true' : 'false',
  'import.meta.env.SSR': 'false',
  'import.meta.env.VITE_API_BASE_URL': JSON.stringify(env.VITE_API_BASE_URL || '/api'),
  'import.meta.env.VITE_HOCUSPOCUS_URL': JSON.stringify(
    env.VITE_HOCUSPOCUS_URL || 'ws://localhost:1234'
  ),
})

const createDefineReplacer = values => {
  const keys = Object.keys(values).sort((a, b) => b.length - a.length)
  const pattern = new RegExp(keys.map(escapeRegExp).join('|'), 'g')
  return {
    name: 'project-define-replacer',
    enforce: 'pre',
    apply: 'build',
    transform(code, id) {
      if (!id || id.includes('node_modules')) return null
      if (!pattern.test(code)) return null
      pattern.lastIndex = 0
      return {
        code: code.replace(pattern, match => values[match] ?? match),
        map: null,
      }
    },
  }
}

const MANUAL_CHUNK_GROUPS = [
  {
    name: 'vendor',
    deps: [
      'vue',
      'vue-router',
      'pinia',
      'axios',
      'dayjs',
    ],
  },
  {
    name: 'feature-vendor',
    deps: [
      'chart.js',
      'dhtmlx-gantt',
      '@fullcalendar/daygrid',
      '@fullcalendar/interaction',
      '@fullcalendar/vue3',
    ],
  },
  {
    name: 'tiptap-vendor',
    deps: [
      '@tiptap/core',
      '@tiptap/starter-kit',
      '@tiptap/vue-3',
      '@tiptap/pm',
      'prosemirror-commands',
      'prosemirror-dropcursor',
      'prosemirror-gapcursor',
      'prosemirror-history',
      'prosemirror-keymap',
      'prosemirror-model',
      'prosemirror-schema-list',
      'prosemirror-state',
      'prosemirror-transform',
      'prosemirror-view',
    ],
    match: id =>
      id.includes('/node_modules/@tiptap/extension-') ||
      id.includes('\\node_modules\\@tiptap\\extension-'),
  },
  {
    name: 'collab-vendor',
    deps: [
      'yjs',
      '@hocuspocus/provider',
      '@tiptap/extension-collaboration',
      '@tiptap/extension-collaboration-cursor',
    ],
  },
]

const resolveManualChunk = id => {
  if (!id || !id.includes('node_modules')) return undefined
  for (const group of MANUAL_CHUNK_GROUPS) {
    if (group.match?.(id)) return group.name
    if (group.deps?.some(dep => id.includes(`/node_modules/${dep}/`) || id.includes(`\\node_modules\\${dep}\\`))) {
      return group.name
    }
  }
  return undefined
}

// https://vitejs.dev/config/
export default defineConfig(({ mode }) => {
  const env = loadEnv(mode, process.cwd(), '')
  const defineValues = createDefineValues(mode, env)
  const apiProxyTarget = env.VITE_API_PROXY_TARGET || 'http://127.0.0.1:8080'

  return {
    define: defineValues,
    plugins: [createDefineReplacer(defineValues), vue()],
    esbuild: {
      target: 'es2020',
      drop: mode === 'production' ? ['console', 'debugger'] : [],
    },
    resolve: {
      preserveSymlinks: true,
      alias: {
        '@': resolve(__dirname, 'src'),
      },
    },
    server: {
      host: '127.0.0.1',
      proxy: {
        '/api': {
          target: apiProxyTarget,
          changeOrigin: true,
        },
        // WebSocket/SockJS (STOMP) endpoint is hosted by backend at /ws
        '/ws': {
          target: apiProxyTarget,
          changeOrigin: true,
          ws: true,
        },
      },
    },
    build: {
      minify: mode === 'production' ? 'esbuild' : false,
      cssMinify: mode === 'production',
      reportCompressedSize: mode === 'production',
      rollupOptions: {
        output: {
          manualChunks: resolveManualChunk,
        },
      },
      chunkSizeWarningLimit: 1600,
    },
  }
})
