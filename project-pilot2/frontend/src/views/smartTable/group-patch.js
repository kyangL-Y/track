// 分组功能补丁代码
// 请将以下代码手动添加到 SmartTableIndex.vue

// 1. 在 getRecordTitle 函数后添加 toggleGroupCollapse 函数（约1408行后）
/*
function toggleGroupCollapse(groupKey) {
  if (collapsedGroups.value.has(groupKey)) {
    collapsedGroups.value.delete(groupKey)
  } else {
    collapsedGroups.value.add(groupKey)
  }
}
*/

// 2. 替换 tbody 部分（约270-313行）
// 将原来的单层循环替换为以下分组+非分组双模式：
/*
<tbody>
  <template v-if="groupedGridData">
    <template v-for="(rows, groupKey) in groupedGridData" :key="groupKey">
      <tr class="st-group-header bg-gray-100 dark:bg-gray-700">
        <td :colspan="tableData.fields.length + 2" class="st-td">
          <div class="flex items-center gap-2 font-medium">
            <span @click="toggleGroupCollapse(groupKey)" class="cursor-pointer text-gray-500 hover:text-gray-700">
              <span v-if="collapsedGroups.has(groupKey)" class="icon-arrow-right text-xs"></span>
              <span v-else class="icon-arrow-down text-xs"></span>
            </span>
            <span>{{ groupKey }}</span>
            <span class="text-xs text-gray-500 font-normal">({{ rows.length }})</span>
          </div>
        </td>
      </tr>
      <template v-if="!collapsedGroups.has(groupKey)">
        <tr v-for="(row, rowIndex) in rows" :key="row._id" class="st-row group" :class="['st-row-' + rowHeight, { 'st-row-selected': selectedRecords.includes(row._id) }, getRecordColorClass(row)]">
          <td class="st-td st-td-checkbox">
            <input type="checkbox" :checked="selectedRecords.includes(row._id)" @change="toggleSelect(row._id)" class="w-3.5 h-3.5 rounded" />
          </td>
          <td v-for="field in tableData.fields" :key="field.id" class="st-td" :style="{ width: (field.width || 150) + 'px', minWidth: (field.width || 150) + 'px' }" @dblclick="startCellEdit(rowIndex, field.fieldKey)">
            <template v-if="editingCell?.row === rowIndex && editingCell?.col === field.fieldKey">
              <CellEditor :field="field" :value="row[field.fieldKey]" @save="saveCellEdit(row, field.fieldKey, $event)" @cancel="editingCell = null" />
            </template>
            <template v-else>
              <CellRenderer :field="field" :value="row[field.fieldKey]" />
            </template>
          </td>
          <td class="st-td w-10">
            <button @click="openRecordContextMenu($event, row)" class="opacity-0 group-hover:opacity-100 text-gray-400 hover:text-gray-600 p-1">
              <span class="icon-more text-xs"></span>
            </button>
          </td>
        </tr>
      </template>
    </template>
  </template>
  <template v-else>
    <!-- 原有的非分组渲染保持不变 -->
  </template>
</tbody>
*/

// 3. 添加分组面板（在 SortPanel 后，约515行）
/*
<Teleport to="body">
  <div v-if="showGroupPanel" @click.self="showGroupPanel = false" class="fixed inset-0 z-50 flex items-center justify-center bg-black bg-opacity-50">
    <div class="bg-white dark:bg-gray-900 rounded-lg w-[400px] p-6 shadow-xl">
      <div class="flex items-center justify-between mb-4">
        <h3 class="text-xl font-semibold">分组设置</h3>
        <button @click="showGroupPanel = false" class="text-gray-400 hover:text-gray-600">
          <span class="icon-close text-xl"></span>
        </button>
      </div>
      <div class="space-y-3">
        <div v-if="groupByField" class="flex items-center justify-between p-3 bg-gray-50 dark:bg-gray-800 rounded-lg">
          <div class="flex items-center gap-2">
            <span class="icon-list text-brandColor"></span>
            <span class="font-medium">{{ tableData.fields.find(f => f.fieldKey === groupByField)?.name }}</span>
          </div>
          <button @click="groupByField = null; collapsedGroups.clear(); showGroupPanel = false" class="text-red-500 hover:text-red-600 text-sm">
            取消分组
          </button>
        </div>
        <div v-else class="text-gray-400 text-sm text-center py-4">
          选择一个字段进行分组
        </div>
        <div class="space-y-1 max-h-[300px] overflow-y-auto">
          <button v-for="field in tableData.fields" :key="field.id" @click="groupByField = field.fieldKey; collapsedGroups.clear(); showGroupPanel = false" class="w-full flex items-center gap-2 px-3 py-2 rounded-lg hover:bg-gray-100 dark:hover:bg-gray-700 text-left" :class="groupByField === field.fieldKey ? 'bg-brandColor text-white' : ''">
            <span :class="getFieldIcon(field.fieldType)" class="text-sm"></span>
            <span>{{ field.name }}</span>
          </button>
        </div>
      </div>
    </div>
  </div>
</Teleport>
*/

// 4. 添加样式（在 style 标签内，约1500行后）
/*
.st-group-header {
  position: sticky;
  top: 42px;
  z-index: 5;
}
*/
