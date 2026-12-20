<template>
  <el-dialog
    v-model="visible"
    :title="title"
    width="700px"
    :close-on-click-modal="false"
    @close="handleClose"
  >
    <el-form :model="formData" label-width="120px">
      <!-- 基础设置 -->
      <GuideLink topic="columns" />
      <el-divider content-position="left">{{ sysText('基础设置') }}</el-divider>

      <el-form-item :label="sysText('列表多选')">
        <template #label="{ label: caption }"><GuideHint hint="search">{{ caption }}</GuideHint></template>
        <el-switch
          v-model="formData.enableCheckbox"
          :active-value="1"
          :inactive-value="0"
          :active-text="sysText('启用')"
          :inactive-text="sysText('不启用')"
        />
        <span class="form-tip">{{ sysText('启用后列表页会显示复选框，支持批量操作') }}</span>
      </el-form-item>

      <!-- 分页设置 -->
      <el-divider content-position="left">{{ sysText('分页设置') }}</el-divider>

      <el-form-item :label="sysText('启用分页')">
        <template #label="{ label: caption }"><GuideHint hint="search">{{ caption }}</GuideHint></template>
        <el-switch
          v-model="formData.enablePagination"
          :active-value="1"
          :inactive-value="0"
          :active-text="sysText('启用')"
          :inactive-text="sysText('不启用')"
        />
      </el-form-item>

      <el-form-item v-if="formData.enablePagination === 1" :label="sysText('默认每页条数')">
        <template #label="{ label: caption }"><GuideHint hint="search">{{ caption }}</GuideHint></template>
        <el-select v-model="formData.defaultPageSize" style="width: 200px">
          <el-option :label="sysText('10条/页')" :value="10" />
          <el-option :label="sysText('20条/页')" :value="20" />
          <el-option :label="sysText('50条/页')" :value="50" />
          <el-option :label="sysText('100条/页')" :value="100" />
        </el-select>
        <span class="form-tip">{{ sysText('默认值为10条/页') }}</span>
      </el-form-item>

      <!-- 排序设置 -->
      <el-divider content-position="left">{{ sysText('排序设置') }}</el-divider>

      <el-form-item :label="sysText('排序字段')">
        <template #label="{ label: caption }"><GuideHint hint="search">{{ caption }}</GuideHint></template>
        <el-select
          v-model="formData.sortField"
          clearable
          :placeholder="sysText('选择已配置的列作为排序字段')"
          style="width: 100%"
        >
          <el-option
            v-for="col in columns"
            :key="col.field"
            :label="(col as any).columnName || col.field"
            :value="col.field"
          />
        </el-select>
        <span class="form-tip">{{ sysText('只允许选择已配置的列（白名单验证）') }}</span>
      </el-form-item>

      <el-form-item :label="sysText('排序规则')">
        <template #label="{ label: caption }"><GuideHint hint="search">{{ caption }}</GuideHint></template>
        <el-radio-group v-model="formData.sortOrder">
          <el-radio value="ASC">{{ sysText('升序 (ASC)') }}</el-radio>
          <el-radio value="DESC">{{ sysText('降序 (DESC)') }}</el-radio>
        </el-radio-group>
      </el-form-item>
    </el-form>

    <template #footer>
      <el-space>
        <el-button icon="Close" @click="handleCancel">{{ sysText('取消') }}</el-button>
        <el-button icon="Check" type="primary" @click="handleConfirm">{{ sysText('确定') }}</el-button>
      </el-space>
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
import GuideHint from '@/modules/system/views/menu/editor/GuideHint.vue'
import GuideLink from '@/modules/system/views/menu/editor/GuideLink.vue'
import { sysText } from '@/locales/systemText'
import { ref, computed, watch } from 'vue'
import type { ColumnConfig } from '@/modules/system/api/menu'

interface TableSettingsData {
  enableCheckbox: number
  enablePagination: number
  defaultPageSize: number
  sortField: string
  sortOrder: 'ASC' | 'DESC'
}

interface Props {
  modelValue: boolean
  title?: string
  columns: ColumnConfig[]
  settings?: TableSettingsData
}

interface Emits {
  (e: 'update:modelValue', value: boolean): void
  (e: 'confirm', value: TableSettingsData): void
}

const props = withDefaults(defineProps<Props>(), {
  title: sysText('表格设置'),
  settings: () => ({
    enableCheckbox: 0,
    enablePagination: 1,
    defaultPageSize: 10,
    sortField: '',
    sortOrder: 'ASC'
  })
})

const emit = defineEmits<Emits>()

const visible = computed({
  get: () => props.modelValue,
  set: (val) => emit('update:modelValue', val)
})

const formData = ref<TableSettingsData>({
  enableCheckbox: 0,
  enablePagination: 1,
  defaultPageSize: 10,
  sortField: '',
  sortOrder: 'ASC'
})

// 监听 settings 变化，更新表单数据
watch(() => props.settings, (newSettings) => {
  if (newSettings) {
    formData.value = { ...newSettings }
  }
}, { immediate: true, deep: true })

const handleConfirm = () => {
  emit('confirm', { ...formData.value })
  handleClose()
}

const handleCancel = () => {
  handleClose()
}

const handleClose = () => {
  visible.value = false
}
</script>

<style scoped lang="scss">
.form-tip {
  margin-left: 12px;
  font-size: 12px;
  color: #909399;
}

:deep(.el-divider__text) {
  font-size: 14px;
  font-weight: 500;
  color: #303133;
}
</style>
