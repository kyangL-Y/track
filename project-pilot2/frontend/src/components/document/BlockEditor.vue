<template>
  <div class="block-editor">
    <div class="editor-toolbar">
      <slot name="toolbar">
        <button
          v-for="blockType in blockTypes"
          :key="blockType.type"
          type="button"
          :class="['toolbar-btn', { active: currentBlockType === blockType.type }]"
          :title="blockType.description"
          @click="addBlock(blockType.type)"
        >
          <i :class="blockType.icon"></i>
          <span>{{ blockType.label }}</span>
        </button>
      </slot>
    </div>

    <div ref="editorRef" class="editor-content">
      <editor-content :editor="editor" />
      <BubbleMenu v-if="editor && editable" :editor="editor" :should-show="shouldShowBubbleMenu">
        <EditorAIToolbar
          :selected-text="selectedText"
          editor-type="tiptap"
          @replace="handleAIReplace"
          @insert="handleAIInsert"
          @close="selectedText = ''"
        />
      </BubbleMenu>
    </div>

    <div v-if="isCollaborating" class="collaboration-cursors">
      <div
        v-for="cursor in cursors"
        :key="cursor.name"
        class="cursor"
        :style="{ left: cursor.position.x + 'px', top: cursor.position.y + 'px' }"
      >
        <div class="cursor-avatar">
          <img :src="cursor.avatar" :alt="cursor.name" />
        </div>
        <div class="cursor-name">{{ cursor.name }}</div>
      </div>
    </div>
  </div>
</template>

<script setup>
  import { ref, onMounted, onBeforeUnmount, watch } from 'vue'
  import { useEditor, EditorContent } from '@tiptap/vue-3'
  import { BubbleMenu } from '@tiptap/vue-3/menus'
  import StarterKit from '@tiptap/starter-kit'
  import TaskItem from '@tiptap/extension-task-item'
  import TaskList from '@tiptap/extension-task-list'
  import Link from '@tiptap/extension-link'
  import Placeholder from '@tiptap/extension-placeholder'
  import Collaboration from '@tiptap/extension-collaboration'
  import CollaborationCursor from '@tiptap/extension-collaboration-cursor'
  import { HocuspocusProvider } from '@hocuspocus/provider'
  import * as y from 'yjs'
  import EditorAIToolbar from '@/components/ai/EditorAIToolbar.vue'

  // Props
  const props = defineProps({
    modelValue: {
      type: String,
      default: '',
    },
    documentId: {
      type: String,
      required: true,
    },
    editable: {
      type: Boolean,
      default: true,
    },
    placeholder: {
      type: String,
      default: '输入 "/" 来插入块...',
    },
    enableCollaboration: {
      type: Boolean,
      default: false,
    },
    collaborationUrl: {
      type: String,
      default: '',
    },
    collaborationToken: {
      type: String,
      default: '',
    },
    user: {
      type: Object,
      default: () => ({
        name: 'Anonymous',
        color: '#f783ac',
        avatar: 'https://api.dicebear.com/7.x/avataaars/svg?seed=Anonymous',
      }),
    },
  })

  // Emits
  const emit = defineEmits([
    'update:modelValue',
    'update',
    'block-add',
    'block-update',
    'block-delete',
  ])

  // Refs
  const editorRef = ref(null)
  const isCollaborating = ref(false)
  const cursors = ref([])
  const selectedText = ref('')
  const selectionRange = ref({ from: 0, to: 0 })
  let provider = null
  let ydoc = null

  // Block types configuration
  const blockTypes = [
    { type: 'paragraph', label: '文本', icon: 'fas fa-paragraph', description: '普通文本段落' },
    { type: 'heading', label: '标题', icon: 'fas fa-heading', description: '标题' },
    { type: 'bulletList', label: '无序列表', icon: 'fas fa-list-ul', description: '无序列表' },
    { type: 'orderedList', label: '有序列表', icon: 'fas fa-list-ol', description: '有序列表' },
    { type: 'taskList', label: '任务列表', icon: 'fas fa-tasks', description: '可勾选的任务列表' },
    { type: 'codeBlock', label: '代码块', icon: 'fas fa-code', description: '代码块' },
    { type: 'blockquote', label: '引用', icon: 'fas fa-quote-left', description: '引用块' },
    { type: 'divider', label: '分割线', icon: 'fas fa-minus', description: '分割线' },
  ]

  // Current block type for toolbar
  const currentBlockType = ref('paragraph')

  // Initialize Yjs for collaboration
  const initCollaboration = () => {
    if (!props.enableCollaboration) return

    ydoc = new y.Doc()

    provider = new HocuspocusProvider({
      appId: 'project-pilot-docs',
      url: props.collaborationUrl || import.meta.env.VITE_HOCUSPOCUS_URL || 'ws://localhost:1234',
      name: props.documentId,
      document: ydoc,
      // Optional: pass from parent when server requires auth
      token: props.collaborationToken || undefined,
    })

    provider.on('status', event => {
      isCollaborating.value = event.status === 'connected'
    })

    provider.on('awareness-change', states => {
      cursors.value = Array.from(states.values())
        .filter(state => state.user !== props.user.name)
        .map(state => ({
          name: state.user.name,
          avatar:
            state.user.avatar ||
            `https://api.dicebear.com/7.x/avataaars/svg?seed=${state.user.name}`,
          position: state.cursor || { x: 0, y: 0 },
        }))
    })
  }

  // Initialize TipTap editor
  const editor = useEditor({
    content: props.modelValue,
    editable: props.editable,
    extensions: [
      StarterKit.configure({
        heading: {
          levels: [1, 2, 3, 4, 5, 6],
        },
      }),
      TaskList.configure({
        HTMLAttributes: {
          class: 'task-list',
        },
      }),
      TaskItem.configure({
        HTMLAttributes: {
          class: 'task-item',
        },
      }),
      Link.configure({
        openOnClick: false,
        HTMLAttributes: {
          class: 'text-blue-500 underline hover:text-blue-700',
        },
      }),
      Placeholder.configure({
        placeholder: props.placeholder,
      }),
      ...(props.enableCollaboration
        ? [
            Collaboration.configure({
              document: ydoc?.get('prosemirror', y.XmlFragment),
            }),
            CollaborationCursor.configure({
              provider: provider,
              user: props.user,
            }),
          ]
        : []),
    ],
    onUpdate: ({ editor }) => {
      const html = editor.getHTML()
      emit('update:modelValue', html)
      emit('update', { html, json: editor.getJSON() })
    },
    onSelectionUpdate: ({ editor }) => {
      const { from, to } = editor.state.selection
      if (from !== to) {
        selectedText.value = editor.state.doc.textBetween(from, to, ' ')
        selectionRange.value = { from, to }
      } else {
        selectedText.value = ''
      }
      const selectedNode = editor.state.doc.nodeAt(from)
      if (selectedNode) {
        currentBlockType.value = selectedNode.type.name
      }
    },
  })

  // BubbleMenu visibility
  const shouldShowBubbleMenu = ({ editor }) => {
    const { from, to } = editor.state.selection
    return from !== to && editor.state.doc.textBetween(from, to, ' ').trim().length > 0
  }

  // AI toolbar handlers
  const handleAIReplace = newText => {
    if (!editor.value) return
    const { from, to } = selectionRange.value
    editor.value.chain().focus().deleteRange({ from, to }).insertContentAt(from, newText).run()
    selectedText.value = ''
  }

  const handleAIInsert = newText => {
    if (!editor.value) return
    const { to } = selectionRange.value
    editor.value.chain().focus().insertContentAt(to, newText).run()
  }

  // Add block at current position
  const addBlock = type => {
    if (!editor.value) return

    const { from } = editor.value.state.selection
    const chain = editor.value.chain()

    switch (type) {
      case 'paragraph':
        chain.setParagraph().run()
        break
      case 'heading':
        chain.toggleHeading({ level: 2 }).run()
        break
      case 'bulletList':
        chain.toggleBulletList().run()
        break
      case 'orderedList':
        chain.toggleOrderedList().run()
        break
      case 'taskList':
        chain.toggleTaskList().run()
        break
      case 'codeBlock':
        chain.toggleCodeBlock().run()
        break
      case 'blockquote':
        chain.toggleBlockquote().run()
        break
      case 'divider':
        chain.setHorizontalRule().run()
        break
    }

    emit('block-add', { type, position: from })
  }

  // Watch for content changes
  watch(
    () => props.modelValue,
    newValue => {
      if (editor.value && editor.value.getHTML() !== newValue) {
        editor.value.commands.setContent(newValue, false)
      }
    }
  )

  // Watch for editable changes
  watch(
    () => props.editable,
    newValue => {
      if (editor.value) {
        editor.value.setEditable(newValue)
      }
    }
  )

  // Lifecycle
  onMounted(() => {
    if (props.enableCollaboration) {
      initCollaboration()
    }
  })

  onBeforeUnmount(() => {
    if (editor.value) {
      editor.value.destroy()
    }
    if (provider) {
      provider.destroy()
    }
    if (ydoc) {
      ydoc.destroy()
    }
  })

  // Expose methods
  defineExpose({
    addBlock,
    editor,
    selectedText,
    selectionRange,
    focus: () => editor.value?.commands.focus(),
    blur: () => editor.value?.commands.blur(),
    getJSON: () => editor.value?.getJSON(),
    getHTML: () => editor.value?.getHTML(),
    setContent: content => editor.value?.commands.setContent(content, false),
  })
</script>

<style scoped>
  .block-editor {
    border: 1px solid #e2e8f0;
    border-radius: 16px;
    background: linear-gradient(180deg, #ffffff 0%, #f8fafc 100%);
    overflow: hidden;
    box-shadow: 0 12px 32px rgba(15, 23, 42, 0.08);
    height: 100%;
  }

  .editor-toolbar {
    display: flex;
    gap: 8px;
    padding: 10px 12px;
    background: rgba(248, 250, 252, 0.92);
    border-bottom: 1px solid #e2e8f0;
    flex-wrap: wrap;
  }

  .toolbar-btn {
    display: flex;
    align-items: center;
    gap: 4px;
    padding: 7px 12px;
    border: 1px solid #e2e8f0;
    border-radius: 999px;
    background: white;
    color: #334155;
    font-size: 13px;
    font-weight: 600;
    cursor: pointer;
    transition: all 0.2s;
  }

  .toolbar-btn:hover {
    background: #eff6ff;
    border-color: #bfdbfe;
    color: #1d4ed8;
  }

  .toolbar-btn.active {
    background: linear-gradient(135deg, #2563eb 0%, #4f46e5 100%);
    color: white;
    border-color: transparent;
    box-shadow: 0 8px 18px rgba(37, 99, 235, 0.22);
  }

  .toolbar-btn i {
    width: 16px;
    text-align: center;
  }

  .editor-content {
    padding: 0;
    min-height: 420px;
    max-height: none;
    overflow-y: auto;
    background: white;
  }

  .editor-content :deep(.ProseMirror) {
    outline: none;
    min-height: 100%;
    padding: 24px 28px 40px;
    color: #1e293b;
    line-height: 1.8;
  }

  .editor-content :deep(.ProseMirror p.is-editor-empty:first-child::before) {
    content: attr(data-placeholder);
    float: left;
    color: #adb5bd;
    pointer-events: none;
    height: 0;
  }

  .editor-content :deep(.ProseMirror h1) {
    font-size: 2rem;
    line-height: 1.2;
    font-weight: 800;
    margin: 0 0 1rem;
    color: #0f172a;
  }

  .editor-content :deep(.ProseMirror h2) {
    font-size: 1.5rem;
    line-height: 1.3;
    font-weight: 700;
    margin: 2rem 0 0.85rem;
    color: #0f172a;
  }

  .editor-content :deep(.ProseMirror h3) {
    font-size: 1.25rem;
    line-height: 1.4;
    font-weight: 700;
    margin: 1.6rem 0 0.7rem;
    color: #0f172a;
  }

  .editor-content :deep(.ProseMirror p) {
    margin: 0 0 0.95rem;
  }

  .editor-content :deep(.ProseMirror ul),
  .editor-content :deep(.ProseMirror ol) {
    margin: 0 0 1rem 1.25rem;
    padding: 0;
  }

  .editor-content :deep(.ProseMirror li) {
    margin: 0.3rem 0;
  }

  .editor-content :deep(.ProseMirror code) {
    background: #eff1f5;
    border-radius: 6px;
    padding: 0.15rem 0.4rem;
    font-family: 'Consolas', 'Monaco', 'Courier New', monospace;
    font-size: 0.9em;
    color: #be123c;
  }

  .editor-content :deep(.task-list) {
    list-style: none;
    padding: 0;
    margin-left: 0;
  }

  .editor-content :deep(.task-item) {
    display: flex;
    align-items: flex-start;
    gap: 8px;
  }

  .editor-content :deep(.task-item > input[type='checkbox']) {
    margin-top: 4px;
    cursor: pointer;
  }

  .editor-content :deep(.task-item > div) {
    flex: 1;
  }

  .editor-content :deep(pre) {
    background: #0f172a;
    color: #e2e8f0;
    border-radius: 14px;
    padding: 16px;
    overflow-x: auto;
    font-family: 'Consolas', 'Monaco', 'Courier New', monospace;
  }

  .editor-content :deep(pre code) {
    background: transparent;
    color: inherit;
    padding: 0;
  }

  .editor-content :deep(blockquote) {
    border-left: 4px solid #60a5fa;
    padding: 10px 0 10px 16px;
    margin: 16px 0;
    color: #475569;
    background: #eff6ff;
    border-radius: 0 12px 12px 0;
  }

  .editor-content :deep(hr) {
    border: none;
    border-top: 1px solid #cbd5e1;
    margin: 24px 0;
  }

  .collaboration-cursors {
    position: relative;
    pointer-events: none;
  }

  .cursor {
    position: absolute;
    pointer-events: none;
    z-index: 1000;
    transition: all 0.1s ease;
  }

  .cursor-avatar {
    width: 32px;
    height: 32px;
    border-radius: 50%;
    overflow: hidden;
    border: 2px solid white;
    box-shadow: 0 2px 4px rgba(0, 0, 0, 0.2);
  }

  .cursor-avatar img {
    width: 100%;
    height: 100%;
    object-fit: cover;
  }

  .cursor-name {
    position: absolute;
    top: 100%;
    left: 50%;
    transform: translateX(-50%);
    margin-top: 4px;
    padding: 2px 8px;
    background: rgba(0, 0, 0, 0.8);
    color: white;
    font-size: 12px;
    border-radius: 4px;
    white-space: nowrap;
  }

  :global(.dark) .block-editor {
    border-color: #1f2937;
    background: linear-gradient(180deg, #0f172a 0%, #020617 100%);
    box-shadow: 0 14px 30px rgba(2, 6, 23, 0.42);
  }

  :global(.dark) .editor-toolbar {
    background: rgba(15, 23, 42, 0.94);
    border-bottom-color: #1f2937;
  }

  :global(.dark) .toolbar-btn {
    border-color: #334155;
    background: #0f172a;
    color: #cbd5e1;
  }

  :global(.dark) .toolbar-btn:hover {
    background: #1e293b;
    border-color: #475569;
    color: #f8fafc;
  }

  :global(.dark) .editor-content {
    background: #020617;
  }

  :global(.dark) .editor-content .ProseMirror {
    color: #e2e8f0;
  }

  :global(.dark) .editor-content .ProseMirror h1,
  :global(.dark) .editor-content .ProseMirror h2,
  :global(.dark) .editor-content .ProseMirror h3 {
    color: #f8fafc;
  }

  :global(.dark) .editor-content .ProseMirror code {
    background: #1e293b;
    color: #fda4af;
  }

  :global(.dark) .editor-content blockquote {
    color: #cbd5e1;
    background: rgba(30, 41, 59, 0.92);
    border-left-color: #60a5fa;
  }
</style>
