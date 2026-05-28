import { describe, expect, it } from 'vitest'
import { serializeRichTextToMarkdown } from '../richTextMarkdown.js'

describe('serializeRichTextToMarkdown', () => {
  it('serializes headings, inline marks and links into markdown', () => {
    const result = serializeRichTextToMarkdown({
      type: 'doc',
      content: [
        {
          type: 'heading',
          attrs: { level: 2 },
          content: [{ type: 'text', text: '知识库编辑器' }],
        },
        {
          type: 'paragraph',
          content: [
            { type: 'text', text: '支持' },
            { type: 'text', text: '加粗', marks: [{ type: 'bold' }] },
            { type: 'text', text: '、' },
            { type: 'text', text: '斜体', marks: [{ type: 'italic' }] },
            { type: 'text', text: '和' },
            {
              type: 'text',
              text: '链接',
              marks: [{ type: 'link', attrs: { href: 'https://example.com/docs' } }],
            },
          ],
        },
      ],
    })

    expect(result).toBe('## 知识库编辑器\n\n支持**加粗**、*斜体*和[链接](https://example.com/docs)')
  })

  it('serializes lists, nested lists and task items', () => {
    const result = serializeRichTextToMarkdown({
      type: 'doc',
      content: [
        {
          type: 'bulletList',
          content: [
            {
              type: 'listItem',
              content: [
                {
                  type: 'paragraph',
                  content: [{ type: 'text', text: '切换到富文本' }],
                },
                {
                  type: 'orderedList',
                  attrs: { start: 1 },
                  content: [
                    {
                      type: 'listItem',
                      content: [
                        {
                          type: 'paragraph',
                          content: [{ type: 'text', text: '保留自动保存' }],
                        },
                      ],
                    },
                  ],
                },
              ],
            },
          ],
        },
        {
          type: 'taskList',
          content: [
            {
              type: 'taskItem',
              attrs: { checked: true },
              content: [
                {
                  type: 'paragraph',
                  content: [{ type: 'text', text: '同步视图样式' }],
                },
              ],
            },
            {
              type: 'taskItem',
              attrs: { checked: false },
              content: [
                {
                  type: 'paragraph',
                  content: [{ type: 'text', text: '补充测试' }],
                },
              ],
            },
          ],
        },
      ],
    })

    expect(result).toBe(
      '- 切换到富文本\n' + '  1. 保留自动保存\n\n' + '- [x] 同步视图样式\n' + '- [ ] 补充测试'
    )
  })

  it('serializes blockquotes and code blocks without dropping line breaks', () => {
    const result = serializeRichTextToMarkdown({
      type: 'doc',
      content: [
        {
          type: 'blockquote',
          content: [
            {
              type: 'paragraph',
              content: [{ type: 'text', text: '编辑出来什么样，展示就是什么样。' }],
            },
          ],
        },
        {
          type: 'codeBlock',
          attrs: { language: 'js' },
          content: [{ type: 'text', text: "console.log('hello')" }],
        },
        { type: 'horizontalRule' },
      ],
    })

    expect(result).toBe(
      "> 编辑出来什么样，展示就是什么样。\n\n```js\nconsole.log('hello')\n```\n\n---"
    )
  })
})
