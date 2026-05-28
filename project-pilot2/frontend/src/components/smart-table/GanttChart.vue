<template>
  <div class="gantt-wrapper">
    <div class="gantt-toolbar">
      <div class="flex items-center gap-2">
        <button class="gantt-btn" @click="setScale('day')">日</button>
        <button class="gantt-btn" @click="setScale('week')">周</button>
        <button class="gantt-btn" @click="setScale('month')">月</button>
      </div>
      <div class="flex items-center gap-2">
        <button class="gantt-btn" @click="expandAll">全部展开</button>
        <button class="gantt-btn" @click="collapseAll">全部折叠</button>
      </div>
    </div>
    <div ref="ganttContainer" class="gantt-container"></div>
  </div>
</template>

<script setup>
  import { ref, onMounted, onBeforeUnmount, watch } from 'vue'
  import { gantt } from 'dhtmlx-gantt'
  import 'dhtmlx-gantt/codebase/dhtmlxgantt.css'

  const props = defineProps({
    tasks: { type: Array, required: true },
    dependencies: { type: Array, default: () => [] },
  })

  const emit = defineEmits(['task-update', 'dependency-update'])
  const ganttContainer = ref(null)
  let inited = false

  const initGantt = () => {
    gantt.config.date_format = '%Y-%m-%d'
    gantt.config.fit_tasks = true
    gantt.config.auto_scheduling = false
    gantt.config.drag_resize = true
    gantt.config.drag_move = true
    gantt.config.drag_progress = true
    gantt.config.drag_links = true
    gantt.config.show_progress = true
    gantt.config.row_height = 36
    gantt.config.bar_height = 24
    gantt.config.columns = [
      { name: 'text', label: '任务名称', tree: true, width: 200 },
      { name: 'start_date', label: '开始', align: 'center', width: 90 },
      { name: 'end_date', label: '结束', align: 'center', width: 90 },
      {
        name: 'progress',
        label: '进度',
        align: 'center',
        width: 60,
        template: t => Math.round((t.progress || 0) * 100) + '%',
      },
    ]

    gantt.locale.labels = {
      ...gantt.locale.labels,
      new_task: '新任务',
      section_description: '描述',
      section_time: '时间',
    }

    // Events
    gantt.attachEvent('onAfterTaskDrag', id => {
      const task = gantt.getTask(id)
      emit('task-update', {
        taskId: task.originalId,
        startDate: gantt.templates.format_date(task.start_date),
        endDate: gantt.templates.format_date(task.end_date),
        progress: task.progress,
      })
    })

    gantt.attachEvent('onAfterLinkAdd', (id, link) => {
      const src = gantt.getTask(link.source)
      const tgt = gantt.getTask(link.target)
      emit('dependency-update', { from: src.originalId, to: tgt.originalId })
    })

    gantt.init(ganttContainer.value)
    inited = true
    loadData()
  }

  const loadData = () => {
    if (!inited) return
    const data = props.tasks.map((t, i) => ({
      id: i + 1,
      originalId: t.id,
      text: t.title || '未命名',
      start_date: t.start || new Date().toISOString().slice(0, 10),
      end_date: t.end || new Date().toISOString().slice(0, 10),
      progress: (t.progress || 0) / 100,
      parent: t.parentId || 0,
      open: true,
    }))

    const idMap = {}
    props.tasks.forEach((t, i) => {
      idMap[t.id] = i + 1
    })

    const links = props.dependencies
      .filter(d => idMap[d.from] && idMap[d.to])
      .map((d, i) => ({
        id: i + 1,
        source: idMap[d.from],
        target: idMap[d.to],
        type: '0',
      }))

    gantt.clearAll()
    gantt.parse({ data, links })
  }

  const setScale = level => {
    if (level === 'day') {
      gantt.config.scale_unit = 'day'
      gantt.config.date_scale = '%d'
      gantt.config.subscales = [{ unit: 'month', step: 1, date: '%Y年%m月' }]
    } else if (level === 'week') {
      gantt.config.scale_unit = 'week'
      gantt.config.date_scale = '第%W周'
      gantt.config.subscales = [{ unit: 'month', step: 1, date: '%Y年%m月' }]
    } else {
      gantt.config.scale_unit = 'month'
      gantt.config.date_scale = '%Y年%m月'
      gantt.config.subscales = []
    }
    gantt.render()
  }

  const expandAll = () => {
    gantt.eachTask(t => {
      t.$open = true
    })
    gantt.render()
  }
  const collapseAll = () => {
    gantt.eachTask(t => {
      t.$open = false
    })
    gantt.render()
  }

  watch(() => [props.tasks, props.dependencies], loadData, { deep: true })

  onMounted(() => {
    initGantt()
  })
  onBeforeUnmount(() => {
    if (inited) gantt.destructor()
  })
</script>

<style scoped>
  .gantt-wrapper {
    height: 100%;
    display: flex;
    flex-direction: column;
  }
  .gantt-toolbar {
    display: flex;
    justify-content: space-between;
    padding: 8px 12px;
    border-bottom: 1px solid #e5e7eb;
    background: #f9fafb;
  }
  .gantt-btn {
    padding: 4px 12px;
    border: 1px solid #d1d5db;
    border-radius: 4px;
    background: white;
    font-size: 13px;
    cursor: pointer;
  }
  .gantt-btn:hover {
    background: #f3f4f6;
  }
  .gantt-container {
    flex: 1;
    overflow: hidden;
  }
</style>
