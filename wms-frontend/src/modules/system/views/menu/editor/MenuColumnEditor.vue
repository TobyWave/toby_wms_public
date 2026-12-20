<template>
  <MenuVirtualEditorTable
    :row-height="72"
    :rows="rows"
    :max-height="maxHeight"
    :empty-text="sysText('暂无列配置')"
    reorderable
  >
    <template #header>
      <div class="column-grid" :class="{ document: showReadonly }">
        <span class="drag-handle-spacer" />
        <span><GuideHint hint="field">{{ sysText('字段名') }}</GuideHint></span>
        <span><GuideHint hint="field">{{ sysText('列名') }}</GuideHint></span>
        <span><GuideHint hint="field">{{ sysText('备注说明') }}</GuideHint></span>
        <span><GuideHint hint="field">{{ sysText('列宽') }}</GuideHint></span>
        <span><GuideHint hint="control">{{ sysText('控件类型') }}</GuideHint></span>
        <span><GuideHint hint="options">{{ sysText('数据源') }}</GuideHint></span>
        <span><GuideHint hint="search">{{ sysText('列表属性') }}</GuideHint></span>
        <span><GuideHint hint="color">{{ sysText('条件颜色') }}</GuideHint></span>
        <span class="operation-title">{{ sysText('操作') }}</span>
      </div>
    </template>
    <template #default="{ row, index, startDrag }">
      <div class="column-grid" :class="{ document: showReadonly }">
        <button
          type="button"
          class="drag-handle"
          :title="sysText('拖动调整顺序')"
          :aria-label="sysText('拖动调整顺序')"
          @pointerdown="startDrag(index, $event)"
        >⋮⋮</button>
        <input class="column-input" v-model="row.field" :placeholder="sysText('字段名')" />
        <input class="column-input" v-model="row.columnName" :placeholder="sysText('列名')" />
        <input class="column-input" v-model="row.remark" :placeholder="sysText('可填值或字段用途')" type="search" />
        <input class="column-input" v-model="row.width" />
        <MenuDeferredControl :model-value="row.controlTypeCode" :options="controlTypeCodeOptions" :placeholder="sysText('选择')">
          <el-select v-model="row.controlTypeCode" :placeholder="sysText('选择')" size="small">
            <el-option v-for="option in controlTypeCodeOptions" :key="option.value" v-bind="option" />
          </el-select>
        </MenuDeferredControl>
        <div>
          <el-button type="primary" link size="small" @click="$emit('dataSource', index, row)">
            {{ sysText('配置') }}
          </el-button>
          <el-tag v-if="row.dataSource" type="success" size="small">{{ sysText('已配置') }}</el-tag>
        </div>
        <div class="field-properties">
          <label><input type="checkbox" v-model="row.isPrimaryKey" @change="$emit('primaryKey', row)">{{ sysText('主键') }}</label>
          <label v-if="showReadonly"><input type="checkbox" v-model="row.isReadonly">{{ sysText('只读') }}</label>
          <label><input type="checkbox" v-model="row.isHidden">{{ sysText('隐藏') }}</label>
          <label><input type="checkbox" :checked="row.isSortable !== false" @change="row.isSortable = ($event.target as HTMLInputElement).checked">{{ sysText('可排序') }}</label>
          <label><input type="checkbox" v-model="row.isSearchable" @change="$emit('searchable', row)">{{ sysText('查询') }}</label>
          <label><input type="checkbox" v-model="row.isAdvancedSearch" :disabled="!row.isSearchable">{{ sysText('高级') }}</label>
          <label><input type="checkbox" v-model="row.isFuzzySearchable" :disabled="!row.isSearchable">{{ sysText('模糊') }}</label>
        </div>
        <CellColorEditor :column="row" :columns="rows" />
        <el-button
          class="remove-field"
          type="danger"
          link
          :title="sysText('删除')"
          :aria-label="sysText('删除')"
          @click="$emit('remove', index)"
        >
          <el-icon :size="20"><Delete /></el-icon>
        </el-button>
      </div>
    </template>
  </MenuVirtualEditorTable>
</template>

<script setup lang="ts">
import GuideHint from '@/modules/system/views/menu/editor/GuideHint.vue'
import { defineAsyncComponent } from 'vue'
import { computed } from 'vue'
import { Delete } from '@element-plus/icons-vue'
import { sysText } from '@/locales/systemText'
import MenuVirtualEditorTable from './MenuVirtualEditorTable.vue'
import MenuDeferredControl from './MenuDeferredControl.vue'

const CellColorEditor = defineAsyncComponent(() => import('@/modules/system/components/CellColorEditor.vue'))

withDefaults(defineProps<{
  rows: any[]
  showReadonly?: boolean
  maxHeight?: number
}>(), {
  showReadonly: false,
  maxHeight: 450
})

defineEmits<{
  dataSource: [index: number, row: any]
  primaryKey: [row: any]
  searchable: [row: any]
  remove: [index: number]
}>()

const controlTypeCodeOptions = computed(() => [
  { value: 'ControlType_String', label: sysText('文本框') },
  { value: 'ControlType_Password', label: sysText('密码框') },
  { value: 'ControlType_Number', label: sysText('数字框') },
  { value: 'ControlType_Boolean', label: sysText('布尔值') },
  { value: 'ControlType_Date', label: sysText('日期') },
  { value: 'ControlType_DateTime', label: sysText('日期时间') },
  { value: 'ControlType_Select', label: sysText('下拉框') },
  { value: 'ControlType_MultiSelect', label: sysText('多选下拉') },
  { value: 'ControlType_TreeSelect', label: sysText('树形下拉') },
  { value: 'ControlType_MultiTreeSelect', label: sysText('树形多选') },
  { value: 'ControlType_FileUpload', label: sysText('文件上传') },
  { value: 'ControlType_ImageUpload', label: sysText('图片上传') },
  { value: 'ControlType_Color', label: sysText('颜色选择') },
])
</script>

<style scoped>
.column-grid {
  --properties-width: 320px;
  display: grid;
  grid-template-columns: 28px minmax(164px, 1.2fr) minmax(124px, 0.9fr) minmax(132px, 1fr)
    54px 100px 108px var(--properties-width) 82px 56px;
  gap: 6px;
  align-items: center;
  width: 100%;
}
.column-grid.document {
  --properties-width: 368px;
}
.field-properties {
  display: flex;
  flex-wrap: wrap;
  gap: 4px 8px;
}
.field-properties label { display: inline-flex; align-items: center; gap: 3px; font-size: 12px; height: 24px; white-space: nowrap; }
.field-properties input { margin: 0; accent-color: var(--el-color-primary); }
.column-input {
  box-sizing: border-box;
  width: 100%;
  min-width: 0;
  height: 24px;
  padding: 0 7px;
  border: 1px solid var(--el-border-color);
  border-radius: 4px;
  background: var(--el-fill-color-blank);
  color: var(--el-text-color-regular);
  font-size: 12px;
}
.column-input:focus { outline: 1px solid var(--el-color-primary); }
.operation-title, .remove-field { justify-self: center; }
.remove-field { width: 36px; height: 36px; }
.drag-handle-spacer { width: 28px; }
.drag-handle {
  width: 28px;
  height: 28px;
  padding: 0;
  border: 0;
  background: transparent;
  color: var(--el-text-color-secondary);
  cursor: grab;
  touch-action: none;
  user-select: none;
  letter-spacing: -2px;
  line-height: 28px;
}
.drag-handle:active { cursor: grabbing; }
</style>
