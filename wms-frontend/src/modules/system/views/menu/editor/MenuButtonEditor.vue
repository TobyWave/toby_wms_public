<template>
  <MenuVirtualEditorTable reorderable @reorder="syncButtonOrder(rows)" :rows="rows" :max-height="maxHeight" :empty-text="sysText('暂无按钮配置')">
    <template #header>
      <div class="button-grid" :class="{ inline: showInline, nested: nested }">
        <span />
        <span><GuideHint hint="button">{{ sysText('类型') }}</GuideHint></span>
        <span v-if="showInline"><GuideHint hint="inline">{{ sysText('行内编辑') }}</GuideHint></span>
        <span><GuideHint hint="button">{{ sysText('按钮编码') }}</GuideHint></span>
        <span><GuideHint hint="button">{{ sysText('按钮名称') }}</GuideHint></span>
        <span><GuideHint hint="button">{{ sysText('图标') }}</GuideHint></span>
        <span><GuideHint hint="button">{{ sysText('位置') }}</GuideHint></span>
        <span><GuideHint hint="button">{{ sysText('颜色') }}</GuideHint></span>
        <span><GuideHint hint="sql">{{ sysText('SQL/API配置') }}</GuideHint></span>
        <span class="operation-title">{{ sysText('操作') }}</span>
      </div>
    </template>
    <template #default="{ row, index, startDrag }">
      <div class="button-grid" :class="{ inline: showInline, nested: nested }">
        <button
          type="button"
          class="drag-handle"
          :title="sysText('拖动调整顺序')"
          :aria-label="sysText('拖动调整顺序')"
          @pointerdown="startDrag(index, $event)"
        >⋮⋮</button>
        <MenuDeferredControl :model-value="row.typeCode" :options="typeCodeOptions" :placeholder="sysText('选择类型')">
          <el-select v-model="row.typeCode" :placeholder="sysText('选择类型')" size="small" @change="$emit('typeChange', row)">
            <el-option v-for="option in typeCodeOptions" :key="option.value" v-bind="option" />
          </el-select>
        </MenuDeferredControl>
        <div v-if="showInline">
          <el-switch
            v-if="row.typeCode === 'ButtonType_EditButton' || row.typeCode === 'ButtonType_AddButton'"
            v-model="row.inlineEdit"
            size="small"
          />
        </div>
        <el-input
          v-model="row.buttonCode"
          :placeholder="codePlaceholder"
          size="small"
          :class="{ 'button-code-duplicate': duplicate?.(row.buttonCode, index) }"
        />
        <el-input v-model="row.buttonName" :placeholder="sysText('按钮名称')" size="small" />
        <MenuDeferredControl :model-value="row.icon" :placeholder="sysText('自动匹配')">
          <el-select v-model="row.icon" :placeholder="sysText('自动匹配')" size="small" filterable clearable>
            <el-option v-for="icon in iconList" :key="icon.name" :label="iconLabel(icon)" :value="icon.name" />
          </el-select>
        </MenuDeferredControl>
        <MenuDeferredControl :model-value="row.menuPositionCode" :options="menuPositionCodeOptions" :placeholder="sysText('选择位置')">
          <el-select v-model="row.menuPositionCode" :placeholder="sysText('选择位置')" size="small">
            <el-option v-for="option in menuPositionCodeOptions" :key="option.value" v-bind="option" />
          </el-select>
        </MenuDeferredControl>
        <MenuDeferredControl
          v-if="!nested || row.typeCode === 'ButtonType_OperationButton'"
          :model-value="row.colorType" :options="colorTypeOptions"
          :placeholder="sysText('默认')"
        >
          <el-select v-model="row.colorType" :placeholder="sysText('默认')" size="small" clearable>
            <el-option v-for="option in colorTypeOptions" :key="option.value" v-bind="option" />
          </el-select>
        </MenuDeferredControl>
        <span v-else />
        <div>
          <el-button type="primary" link size="small" @click="$emit('configure', index, row)">{{ sysText('配置') }}</el-button>
          <el-tag v-if="configured?.(row)" type="success" size="small">{{ sysText('已配置') }}</el-tag>
        </div>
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
import { Delete } from '@element-plus/icons-vue'
import { syncButtonOrder } from './buttonOrder'
import { computed, watch } from 'vue'
import { sysText } from '@/locales/systemText'
import MenuVirtualEditorTable from './MenuVirtualEditorTable.vue'
import MenuDeferredControl from './MenuDeferredControl.vue'

const props = withDefaults(defineProps<{
  rows: any[]
  iconList: { name: string; label: string }[]
  iconLabel: (icon: { name: string; label: string }) => string
  showInline?: boolean
  allowDialog?: boolean
  allowBatchEdit?: boolean
  nested?: boolean
  maxHeight?: number
  codePlaceholder?: string
  duplicate?: (code: string, index: number) => boolean
  configured?: (row: any) => boolean
}>(), {
  showInline: true,
  allowDialog: true,
  allowBatchEdit: false,
  nested: false,
  maxHeight: 450,
  codePlaceholder: 'btn_operation_xxx'
})

watch(() => props.rows.length, () => syncButtonOrder(props.rows), { immediate: true })

defineEmits<{
  configure: [index: number, row: any]
  typeChange: [row: any]
  remove: [index: number]
}>()

const typeCodeOptions = computed(() => [
  { value: 'ButtonType_AddButton', label: sysText('新增按钮') },
  { value: 'ButtonType_EditButton', label: sysText('编辑按钮') },
  { value: 'ButtonType_DeleteButton', label: sysText('删除按钮') },
  ...(props.allowBatchEdit ? [{ value: 'ButtonType_BatchEditButton', label: sysText('批量编辑') }] : []),
  { value: 'ButtonType_ImportButton', label: sysText('导入按钮') },
  { value: 'ButtonType_ExportButton', label: sysText('导出按钮') },
  { value: 'ButtonType_OperationButton', label: sysText('自定义操作按钮') },
  ...(props.allowDialog ? [{ value: 'ButtonType_CustomDialog', label: sysText('自定义弹窗按钮') }] : []),
])
const menuPositionCodeOptions = computed(() => [
  { value: 'MenuPosition_ButtonBar', label: sysText('按钮栏') },
  { value: 'MenuPosition_Row', label: sysText('行操作') },
  { value: 'MenuPosition_ContextMenu', label: sysText('右键操作') },
])
const colorTypeOptions = computed(() => [
  { value: '', label: sysText('默认') },
  { value: 'primary', label: sysText('蓝色') },
  { value: 'success', label: sysText('绿色') },
  { value: 'warning', label: sysText('橙色') },
  { value: 'danger', label: sysText('红色') },
  { value: 'info', label: sysText('灰色') },
  ...(!props.nested ? [{ value: 'custom-purple', label: sysText('紫色') }] : []),
  ...(!props.nested ? [{ value: 'custom-cyan', label: sysText('青色') }] : []),
  ...(!props.nested ? [{ value: 'custom-pink', label: sysText('粉色') }] : []),
  ...(!props.nested ? [{ value: 'custom-yellow', label: sysText('黄色') }] : []),
  ...(!props.nested ? [{ value: 'custom-deepblue', label: sysText('深蓝') }] : []),
])
</script>

<style scoped>
.button-grid {
  display: grid;
  grid-template-columns: 28px 150px 200px minmax(130px, 1fr) 120px 110px 110px 135px 56px;
  gap: 6px;
  align-items: center;
  width: 100%;
}
.button-grid.inline {
  grid-template-columns: 28px 150px 96px 200px minmax(130px, 1fr) 120px 110px 110px 135px 56px;
}
.button-code-duplicate :deep(.el-input__wrapper) {
  box-shadow: 0 0 0 1px var(--el-color-danger) inset;
}
.operation-title, .remove-field { justify-self: center; }
.remove-field { width: 36px; height: 36px; }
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
