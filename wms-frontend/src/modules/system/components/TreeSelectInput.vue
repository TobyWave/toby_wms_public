<template>
  <el-tree-select
    ref="treeSelectRef"
    v-model="selected"
    :data="treeData"
    node-key="value"
    :props="treeProps"
    :placeholder="placeholder"
    :disabled="disabled"
    :clearable="clearable"
    :multiple="Boolean(multiple)"
    :show-checkbox="Boolean(multiple)"
    :collapse-tags="Boolean(multiple && collapseTags)"
    :collapse-tags-tooltip="Boolean(multiple && collapseTagsTooltip)"
    :check-strictly="Boolean(checkStrictly)"
    :default-expand-all="Boolean(defaultExpandAll)"
    :render-after-expand="false"
    :filter-node-method="filterTreeSelectNode"
    :fit-input-width="fitInputWidth"
    :popper-class="mergedPopperClass"
    filterable
    highlight-current
    style="width: 100%"
  />
</template>

<script setup lang="ts">
import { computed, nextTick, onMounted, ref } from 'vue'
import { buildTreeOptions, filterTreeSelectNode, type TreeOptionSource } from '../composables/treeOptions'

const props = withDefaults(defineProps<{
  options: TreeOptionSource[]
  placeholder?: string
  disabled?: boolean
  clearable?: boolean
  multiple?: boolean
  collapseTags?: boolean
  collapseTagsTooltip?: boolean
  checkStrictly?: boolean
  defaultExpandAll?: boolean
  fitInputWidth?: boolean
  popperClass?: string
}>(), {
  clearable: true,
  multiple: false,
  collapseTags: true,
  collapseTagsTooltip: true,
  checkStrictly: false,
  defaultExpandAll: false,
  fitInputWidth: false
})

const modelValue = defineModel<any>()
const treeSelectRef = ref<any>(null)

const selected = computed({
  get: () => {
    if (props.multiple) {
      if (Array.isArray(modelValue.value)) {
        return modelValue.value.map(v => String(v)).filter(Boolean)
      }
      if (typeof modelValue.value === 'string' && modelValue.value.trim() !== '') {
        return modelValue.value.split(',').map(v => v.trim()).filter(Boolean)
      }
      return []
    }
    if (modelValue.value == null || modelValue.value === '') return ''
    return String(modelValue.value)
  },
  set: (val: any) => {
    if (props.multiple) {
      modelValue.value = Array.isArray(val) ? val.map(v => String(v)).filter(Boolean) : []
      return
    }
    modelValue.value = val ?? ''
  }
})

const treeProps = {
  value: 'value',
  label: 'label',
  children: 'children',
  disabled: 'disabled'
}

const treeData = computed(() =>
  buildTreeOptions(props.options || [], {
    checkStrictly: props.checkStrictly,
    multiple: props.multiple
  })
)

const mergedPopperClass = computed(() =>
  props.popperClass ? `wms-tree-select-dropdown ${props.popperClass}` : 'wms-tree-select-dropdown'
)

// 默认折叠时，确保即使初始值已命中缓存也不自动展开父节点，保持所有分支折叠一致
onMounted(() => {
  if (props.defaultExpandAll) return
  nextTick(() => {
    const nodesMap = treeSelectRef.value?.store?.nodesMap
    if (!nodesMap) return
    Object.values(nodesMap).forEach((node: any) => {
      if (node && typeof node.expanded === 'boolean') {
        node.expanded = false
      }
    })
  })
})
</script>

<style>
.wms-tree-select-dropdown .el-select-dropdown__item.is-disabled {
  color: var(--el-text-color-secondary);
  cursor: pointer;
}
.wms-tree-select-dropdown .el-tree-node__content {
  height: auto;
  min-height: 32px;
}
</style>
