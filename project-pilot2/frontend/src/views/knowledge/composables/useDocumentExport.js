import { ref, computed } from 'vue'

export function useDocumentExport(currentDocument, renderedContent) {
  const showExportMenu = ref(false)

  const exportMarkdown = () => {
    if (!currentDocument.value) return
    const content = currentDocument.value.content || ''
    const filename = `${currentDocument.value.title || 'document'}.md`
    const blob = new Blob([content], { type: 'text/markdown;charset=utf-8' })
    const url = URL.createObjectURL(blob)
    const link = document.createElement('a')
    link.href = url
    link.download = filename
    document.body.appendChild(link)
    link.click()
    document.body.removeChild(link)
    URL.revokeObjectURL(url)
    showExportMenu.value = false
    window.$toast.success('Markdown 已导出')
  }

  const exportHTML = () => {
    if (!currentDocument.value) return
    const htmlContent = `<!DOCTYPE html>
<html lang="zh-CN">
<head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1.0">
  <title>${currentDocument.value.title || 'Document'}</title>
  <style>
    body {
      max-width: 800px;
      margin: 40px auto;
      padding: 20px;
      font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, "Helvetica Neue", Arial, sans-serif;
      line-height: 1.6;
      color: #333;
    }
    h1, h2, h3, h4, h5, h6 {
      margin-top: 24px;
      margin-bottom: 16px;
      font-weight: 600;
      line-height: 1.25;
    }
    h1 { font-size: 2em; border-bottom: 1px solid #eaecef; padding-bottom: 0.3em; }
    h2 { font-size: 1.5em; border-bottom: 1px solid #eaecef; padding-bottom: 0.3em; }
    h3 { font-size: 1.25em; }
    code {
      background-color: #f6f8fa;
      padding: 0.2em 0.4em;
      border-radius: 3px;
      font-family: "SFMono-Regular", Consolas, "Liberation Mono", Menlo, monospace;
      font-size: 85%;
    }
    pre {
      background-color: #f6f8fa;
      padding: 16px;
      border-radius: 6px;
      overflow-x: auto;
    }
    pre code { background-color: transparent; padding: 0; }
    blockquote {
      border-left: 4px solid #dfe2e5;
      padding-left: 16px;
      color: #6a737d;
      margin: 0;
    }
    table { border-collapse: collapse; width: 100%; margin: 16px 0; }
    table th, table td { border: 1px solid #dfe2e5; padding: 6px 13px; }
    table th { background-color: #f6f8fa; font-weight: 600; }
    img { max-width: 100%; border-radius: 6px; }
    a { color: #0366d6; text-decoration: none; }
    a:hover { text-decoration: underline; }
  </style>
</head>
<body>
  <h1>${currentDocument.value.title || 'Document'}</h1>
  ${renderedContent.value}
</body>
</html>`

    const filename = `${currentDocument.value.title || 'document'}.html`
    const blob = new Blob([htmlContent], { type: 'text/html;charset=utf-8' })
    const url = URL.createObjectURL(blob)
    const link = document.createElement('a')
    link.href = url
    link.download = filename
    document.body.appendChild(link)
    link.click()
    document.body.removeChild(link)
    URL.revokeObjectURL(url)
    showExportMenu.value = false
    window.$toast.success('HTML 已导出')
  }

  const copyToClipboard = async () => {
    if (!currentDocument.value) return
    try {
      const textContent = currentDocument.value.content || ''
      await navigator.clipboard.writeText(textContent)
      showExportMenu.value = false
      window.$toast.success('已复制到剪贴板')
    } catch (e) {
      console.error('复制失败:', e)
      window.$toast.error('复制失败，请手动复制')
    }
  }

  return {
    showExportMenu,
    exportMarkdown,
    exportHTML,
    copyToClipboard,
  }
}
