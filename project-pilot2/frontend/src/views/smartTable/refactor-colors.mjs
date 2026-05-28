import { readFileSync, writeFileSync } from 'fs'

const FILE = 'E:/project_tracking/project-pilot/frontend/src/views/SmartTable/SmartTableIndex.vue'
const src = readFileSync(FILE, 'utf8')

const si = src.indexOf('<style scoped>')
const ei = src.indexOf('</style>') + 8
const before = src.slice(0, si)
let css = src.slice(si, ei)

// STEP 1: Remove .dark blocks
const lines = css.split('\n')
const out = []
let i = 0
while (i < lines.length) {
  const t = lines[i].trim()
  const isDark = /^\.dark[\s.,]/.test(t) || /^:deep\(\.dark\s/.test(t)
  if (isDark) {
    let bc = 0,
      op = false,
      j = i
    while (j < lines.length) {
      for (const c of lines[j]) {
        if (c === '{') {
          bc++
          op = true
        }
        if (c === '}') bc--
      }
      if (op && bc === 0) {
        j++
        while (j < lines.length && lines[j].trim() === '') j++
        break
      }
      j++
    }
    i = j
  } else {
    out.push(lines[i])
    i++
  }
}
css = out.join('\n')

// STEP 2: Simple text color replacements
const colorMap = [
  [/color:\s*#0f172a(?![\w])/g, 'color: var(--st-text-primary)'],
  [/color:\s*#1d2129(?![\w])/g, 'color: var(--st-text-primary)'],
  [/color:\s*#1e293b(?![\w])/g, 'color: var(--st-text-primary)'],
  [/color:\s*#111827(?![\w])/g, 'color: var(--st-text-primary)'],
  [/color:\s*#475569(?![\w])/g, 'color: var(--st-text-secondary)'],
  [/color:\s*#4e5969(?![\w])/g, 'color: var(--st-text-secondary)'],
  [/color:\s*#334155(?![\w])/g, 'color: var(--st-text-secondary)'],
  [/color:\s*#64748b(?![\w])/g, 'color: var(--st-text-muted)'],
  [/color:\s*#86909c(?![\w])/g, 'color: var(--st-text-muted)'],
  [/color:\s*#94a3b8(?![\w])/g, 'color: var(--st-text-muted)'],
  [/color:\s*#cbd5e1(?![\w])/g, 'color: var(--st-text-disabled)'],
  [/color:\s*#c9cdd4(?![\w])/g, 'color: var(--st-text-disabled)'],
]
for (const [re, rep] of colorMap) css = css.replace(re, rep)

// Brand colors in color prop
const brandMap = [
  [/color:\s*#6366f1(?![\w])/g, 'color: var(--st-brand)'],
  [/color:\s*#4f46e5(?![\w])/g, 'color: var(--st-brand)'],
  [/color:\s*#818cf8(?![\w])/g, 'color: var(--st-brand)'],
  [/color:\s*#1e40af(?![\w])/g, 'color: var(--st-brand)'],
  [/color:\s*#2563eb(?![\w])/g, 'color: var(--st-brand)'],
  [/color:\s*#1d4ed8(?![\w])/g, 'color: var(--st-brand)'],
  [/color:\s*#3b82f6(?![\w])/g, 'color: var(--st-brand)'],
  [/color:\s*#1e3a8a(?![\w])/g, 'color: var(--st-brand)'],
]
for (const [re, rep] of brandMap) css = css.replace(re, rep)

// Semantic colors in color prop
const semMap = [
  [/color:\s*#dc2626(?![\w])/g, 'color: var(--st-error)'],
  [/color:\s*#ef4444(?![\w])/g, 'color: var(--st-error)'],
  [/color:\s*#f53f3f(?![\w])/g, 'color: var(--st-error)'],
  [/color:\s*#b91c1c(?![\w])/g, 'color: var(--st-error)'],
  [/color:\s*#b45309(?![\w])/g, 'color: var(--st-warning)'],
  [/color:\s*#92400e(?![\w])/g, 'color: var(--st-warning)'],
  [/color:\s*#15803d(?![\w])/g, 'color: var(--st-success)'],
  [/color:\s*#059669(?![\w])/g, 'color: var(--st-success)'],
  [/color:\s*#10b981(?![\w])/g, 'color: var(--st-success)'],
]
for (const [re, rep] of semMap) css = css.replace(re, rep)

// STEP 3: Background solid colors
const bgMap = [
  [/background(?:-color)?:\s*#ffffff(?![\w])/g, m => m.replace(/#ffffff/, 'var(--st-bg-surface)')],
  [/background(?:-color)?:\s*#fff(?![\w])/g, m => m.replace(/#fff/, 'var(--st-bg-surface)')],
  [/background:\s*white(?![-\w])/g, 'background: var(--st-bg-surface)'],
  [/background(?:-color)?:\s*#f8fafc(?![\w])/g, m => m.replace(/#f8fafc/, 'var(--st-bg-body)')],
  [/background(?:-color)?:\s*#fafbfc(?![\w])/g, m => m.replace(/#fafbfc/, 'var(--st-bg-body)')],
  [/background:\s*#f1f5f9(?![\w])/g, 'background: var(--st-bg-sunken)'],
  [/background:\s*#e2e8f0(?![\w])/g, 'background: var(--st-border)'],
  [/background:\s*#cbd5e1(?![\w])/g, 'background: var(--st-border-strong)'],
]
for (const [re, rep] of bgMap) css = css.replace(re, rep)

// STEP 4: Border colors
const bdrMap = [
  [/border(?:-[a-z]+)*:\s*1px\s+solid\s+#e2e8f0/g, m => m.replace(/#e2e8f0/, 'var(--st-border)')],
  [/border(?:-[a-z]+)*-color:\s*#e2e8f0/g, m => m.replace(/#e2e8f0/, 'var(--st-border)')],
  [/border:\s*1px\s+dashed\s+#cbd5e1/g, 'border: 1px dashed var(--st-border-strong)'],
]
for (const [re, rep] of bdrMap) css = css.replace(re, rep)

// STEP 5: Skeleton shimmer
css = css.replace(
  /background:\s*linear-gradient\(90deg,\s*#e2e8f0 25%,\s*#f1f5f9 50%,\s*#e2e8f0 75%\)/,
  'background: linear-gradient(90deg, var(--st-border) 25%, var(--st-bg-sunken) 50%, var(--st-border) 75%)'
)

// Write back
writeFileSync(FILE, before + css, 'utf8')
console.log('Done. Lines:', (before + css).split('\n').length)
