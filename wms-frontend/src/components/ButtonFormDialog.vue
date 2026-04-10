<template>
  <el-dialog
    v-model="visible"
    :title="config?.title || '操作'"
    width="600px"
    :close-on-click-modal="false"
    destroy-on-close
    class="edit-dialog"
    @open="handleDialogOpen"
  >
    <!-- 选择信息提示 -->
    <el-alert
      v-if="selectedCount > 0"
      :title="`已选择 ${selectedCount} 条数据`"
      type="info"
      :closable="false"
      style="margin-bottom: 16px"
    />

    <!-- 动态表单 -->
    <el-form
      ref="formRef"
      :model="internalFormData"
      :rules="formRules"
      label-width="100px"
    >
      <template v-for="field in formFields" :key="field.field">
        <el-form-item
          v-if="!field.isHidden"
          :label="field.columnName || field.field"
          :prop="field.field"
        >
          <!-- 日期选择器 -->
          <el-date-picker
            v-if="field.controlTypeCode === 'ControlType_Date' || field.controlTypeCode === 'DatePicker'"
            v-model="internalFormData[field.field]"
            type="date"
            :placeholder="`请选择${field.columnName || field.field}`"
            clearable
            value-format="YYYY-MM-DD"
            style="width: 100%"
          />

          <!-- 日期时间选择器 -->
          <el-date-picker
            v-else-if="field.controlTypeCode === 'ControlType_DateTime' || field.controlTypeCode === 'DateTimePicker'"
            v-model="internalFormData[field.field]"
            type="datetime"
            :placeholder="`请选择${field.columnName || field.field}`"
            clearable
            value-format="YYYY-MM-DD HH:mm:ss"
            style="width: 100%"
          />

          <!-- 下拉框 -->
          <el-select
            v-else-if="field.controlTypeCode === 'ControlType_Select' || field.controlTypeCode === 'DropDownList'"
            v-model="internalFormData[field.field]"
            :placeholder="`请选择${field.columnName || field.field}`"
            clearable
            style="width: 100%"
          >
            <el-option
              v-for="item in getDataSourceItems(field.dataSource)"
              :key="item.value"
              :label="item.label"
              :value="item.value"
            />
          </el-select>

          <!-- 多选下拉框 -->
          <el-select
            v-else-if="field.controlTypeCode === 'ControlType_MultiSelect'"
            v-model="internalFormData[field.field]"
            :placeholder="`请选择${field.columnName || field.field}`"
            clearable
            multiple
            style="width: 100%"
          >
            <el-option
              v-for="item in getDataSourceItems(field.dataSource)"
              :key="item.value"
              :label="item.label"
              :value="item.value"
            />
          </el-select>

          <!-- 数字输入框 -->
          <el-input-number
            v-else-if="field.controlTypeCode === 'ControlType_Number' || field.controlTypeCode === 'NumberBox'"
            v-model="internalFormData[field.field]"
            :placeholder="`请输入${field.columnName || field.field}`"
            style="width: 100%"
          />

          <!-- 布尔值 -->
          <el-switch
            v-else-if="field.controlTypeCode === 'ControlType_Boolean' || field.controlTypeCode === 'CheckBox'"
            v-model="internalFormData[field.field]"
            :active-value="1"
            :inactive-value="0"
          />

          <!-- 密码框 -->
          <el-input
            v-else-if="field.controlTypeCode === 'PasswordBox'"
            v-model="internalFormData[field.field]"
            type="password"
            show-password
            :placeholder="`请输入${field.columnName || field.field}`"
            clearable
          />

          <!-- 多行文本 -->
          <el-input
            v-else-if="field.controlTypeCode === 'TextArea' || field.controlTypeCode === 'ControlType_MultiLineText'"
            v-model="internalFormData[field.field]"
            type="textarea"
            :rows="3"
            :placeholder="`请输入${field.columnName || field.field}`"
          />

          <!-- 默认文本框 -->
          <el-input
            v-else
            v-model="internalFormData[field.field]"
            :placeholder="`请输入${field.columnName || field.field}`"
            clearable
          />
        </el-form-item>
      </template>
    </el-form>

    <template #footer>
      <el-button @click="handleClose">取消</el-button>
      <el-button type="primary" @click="handleSubmit">确定</el-button>
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import type { ButtonConfig, ButtonFormFieldConfig, DataSourceItem } from '@/modules/system/api/menu'
import { menuApi } from '@/modules/system/api/menu'

interface Props {
  modelValue: boolean
  config: {
    button: ButtonConfig
    menuId: string
    selectedData: any[] | null
    isBatchMode: boolean
    title: string
    submitText: string
  } | null
  formData: Record<string, any>
}

interface Emits {
  (e: 'update:modelValue', value: boolean): void
  (e: 'submit', formData: Record<string, any>): void
}

const props = defineProps<Props>()
const emit = defineEmits<Emits>()

const visible = computed({
  get: () => props.modelValue,
  set: (value) => emit('update:modelValue', value)
})

const selectedCount = computed(() => props.config?.selectedData?.length || 0)

// 内部表单数据（用于双向绑定）
const internalFormData = ref<Record<string, any>>({})

// 解析表单字段
const formFields = computed<ButtonFormFieldConfig[]>(() => {
  if (!props.config?.button.formFields) return []
  try {
    const parsed = JSON.parse(props.config.button.formFields)
    return Array.isArray(parsed) ? parsed : []
  } catch {
    return []
  }
})

// 构建表单验证规则
const formRules = computed(() => {
  const rules: Record<string, any> = {}
  formFields.value.forEach(field => {
    if (field.validationRules && field.validationRules.length > 0) {
      rules[field.field] = field.validationRules.map(rule => ({
        required: rule.type === 'required',
        message: rule.message || `请输入${field.columnName || field.field}`,
        trigger: 'blur'
      }))
    }
  })
  return rules
})

// 数据源缓存
const dataSourceCache = ref<Record<string, DataSourceItem[]>>({})

// 获取数据源选项
const getDataSourceItems = (dataSource?: string): DataSourceItem[] => {
  if (!dataSource) return []

  // 检查缓存
  if (dataSourceCache.value[dataSource]) {
    return dataSourceCache.value[dataSource]
  }

  // 判断是否为数据字典
  if (dataSource.startsWith('DIC:')) {
    // TODO: 从数据字典获取
    return []
  }

  // SQL查询模式 - 异步加载
  loadDataSource(dataSource)
  return []
}

// 加载数据源
const loadDataSource = async (sql: string) => {
  if (dataSourceCache.value[sql]) return

  try {
    const response = await menuApi.queryDataSource(sql)
    dataSourceCache.value[sql] = response.data || response
  } catch (error) {
    console.error('加载数据源失败:', error)
  }
}

// 初始化时预加载数据源
watch(() => props.config, (newConfig) => {
  if (newConfig) {
    formFields.value.forEach(field => {
      if (field.dataSource && !field.dataSource.startsWith('DIC:') && !dataSourceCache.value[field.dataSource]) {
        loadDataSource(field.dataSource)
      }
    })
  }
}, { immediate: true })

// 对话框打开时初始化表单数据
const handleDialogOpen = () => {
  const fields = formFields.value
  internalFormData.value = {}

  fields.forEach((field: any) => {
    if (field.controlTypeCode === 'ControlType_Boolean' || field.controlTypeCode === 'CheckBox') {
      internalFormData.value[field.field] = 0
    } else if (field.controlTypeCode === 'ControlType_MultiSelect') {
      internalFormData.value[field.field] = []
    } else {
      internalFormData.value[field.field] = ''
    }
  })
}

const formRef = ref()

const handleClose = () => {
  visible.value = false
}

const handleSubmit = async () => {
  try {
    await formRef.value?.validate()
    // 发出提交事件，传递内部表单数据
    emit('submit', internalFormData.value)
  } catch (error) {
    ElMessage.warning('请检查表单填写')
  }
}
</script>
