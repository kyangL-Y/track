const BLOCK_NODE_TYPES = new Set([
  'paragraph',
  'heading',
  'bulletList',
  'orderedList',
  'taskList',
  'blockquote',
  'codeBlock',
  'horizontalRule',
])

const escapeMarkdownText = text =>
  String(text || '')
    .replace(/\\/g, '\\\\')
    .replace(/[`*_~[\]]/g, '\\$&')

const prefixLines = (content, prefix) =>
  String(content || '')
    .split('\n')
    .map(line => (line ? `${prefix}${line}` : prefix.trimEnd()))
    .join('\n')

const indentLines = (content, depth = 1) => {
  const indent = '  '.repeat(depth)
  return String(content || '')
    .split('\n')
    .map(line => (line ? `${indent}${line}` : line))
    .join('\n')
}

const applyMarks = (text, marks = []) => {
  if (!text) return ''

  const markMap = new Map(marks.map(mark => [mark.type, mark]))
  const linkMark = markMap.get('link')
  const hasCode = markMap.has('code')
  let result = escapeMarkdownText(text)

  if (hasCode) {
    result = `\`${result.replace(/`/g, '\\`')}\``
  } else {
    if (markMap.has('bold')) result = `**${result}**`
    if (markMap.has('italic')) result = `*${result}*`
    if (markMap.has('strike')) result = `~~${result}~~`
  }

  if (linkMark?.attrs?.href) {
    result = `[${result}](${linkMark.attrs.href})`
  }

  return result
}

const serializeInlineNode = node => {
  if (!node) return ''

  switch (node.type) {
    case 'text':
      return applyMarks(node.text, node.marks)
    case 'hardBreak':
      return '  \n'
    default:
      return serializeNode(node)
  }
}

const serializeInline = content => (content || []).map(serializeInlineNode).join('')

const serializeParagraph = node => serializeInline(node?.content)

const serializeCodeBlock = node => {
  const language = node?.attrs?.language || ''
  const code = (node?.content || [])
    .map(child => child?.text || '')
    .join('')
    .replace(/\n+$/, '')

  return `\`\`\`${language}\n${code}\n\`\`\``
}

const serializeListItem = (node, depth, marker) => {
  const children = node?.content || []
  const lines = []
  const continuationIndent = '  '.repeat(depth + 1)
  let hasPrimaryLine = false

  children.forEach(child => {
    if (child.type === 'paragraph') {
      const text = serializeParagraph(child)
      if (!hasPrimaryLine) {
        lines.push(`${'  '.repeat(depth)}${marker}${text}`.trimEnd())
        hasPrimaryLine = true
      } else if (text) {
        lines.push(`${continuationIndent}${text}`.trimEnd())
      }
      return
    }

    if (child.type === 'bulletList' || child.type === 'orderedList' || child.type === 'taskList') {
      const nested = serializeNode(child, { listDepth: depth + 1 })
      if (nested) lines.push(nested)
      return
    }

    const block = serializeNode(child, { listDepth: depth + 1 })
    if (block) lines.push(indentLines(block, depth + 1))
  })

  if (!hasPrimaryLine) {
    lines.unshift(`${'  '.repeat(depth)}${marker}`.trimEnd())
  }

  return lines.join('\n')
}

const serializeList = (node, context, ordered = false) => {
  const start = Number(node?.attrs?.start || 1)
  return (node?.content || [])
    .map((item, index) =>
      serializeListItem(item, context.listDepth || 0, ordered ? `${start + index}. ` : '- ')
    )
    .join('\n')
}

const serializeTaskList = (node, context) =>
  (node?.content || [])
    .map(item =>
      serializeListItem(item, context.listDepth || 0, `- [${item?.attrs?.checked ? 'x' : ' '}] `)
    )
    .join('\n')

const serializeBlockChildren = (content, context) =>
  (content || [])
    .map(child => serializeNode(child, context))
    .filter(Boolean)
    .join('\n\n')

function serializeNode(node, context = {}) {
  if (!node) return ''

  switch (node.type) {
    case 'doc':
      return serializeBlockChildren(node.content, context)
    case 'paragraph':
      return serializeParagraph(node)
    case 'heading': {
      const level = Math.min(Math.max(Number(node?.attrs?.level || 1), 1), 6)
      return `${'#'.repeat(level)} ${serializeInline(node?.content)}`.trimEnd()
    }
    case 'bulletList':
      return serializeList(node, context)
    case 'orderedList':
      return serializeList(node, context, true)
    case 'taskList':
      return serializeTaskList(node, context)
    case 'blockquote': {
      const inner = serializeBlockChildren(node?.content, context)
      return inner ? prefixLines(inner, '> ') : '> '
    }
    case 'codeBlock':
      return serializeCodeBlock(node)
    case 'horizontalRule':
      return '---'
    case 'text':
      return serializeInlineNode(node)
    case 'hardBreak':
      return '  \n'
    default: {
      if (BLOCK_NODE_TYPES.has(node.type)) {
        return serializeBlockChildren(node?.content, context)
      }
      return serializeInline(node?.content)
    }
  }
}

export function serializeRichTextToMarkdown(document) {
  const markdown = serializeNode(document, { listDepth: 0 })
    .replace(/\n{3,}/g, '\n\n')
    .trim()

  return markdown
}
