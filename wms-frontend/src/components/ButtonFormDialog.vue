<template>
  <el-dialog
    v-model="visible"
    :title="config?.title || sysText('操作')"
    width="600px"
    :close-on-click-modal="false"
    destroy-on-close
    class="edit-dialog"
    @open="handleDialogOpen"
  >
    <!-- 选择信息提示 -->
    <el-alert
      v-if="selectedCount > 0"
      :title="t('message.selectionCount', { n: selectedCount })"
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
            v-if="field.controlTypeCode === 'ControlType_Date'"
            v-model="internalFormData[field.field]"
            type="date"
            :placeholder="t('message.selectPlaceholder', { field: field.columnName || field.field })"
            clearable
            value-format="YYYY-MM-DD"
            style="width: 100%"
          />

          <!-- 日期时间选择器 -->
          <el-date-picker
            v-else-if="field.controlTypeCode === 'ControlType_DateTime'"
            v-model="internalFormData[field.field]"
            type="datetime"
            :placeholder="t('message.selectPlaceholder', { field: field.columnName || field.field })"
            clearable
            value-format="YYYY-MM-DD HH:mm:ss"
            style="width: 100%"
          />

          <!-- 下拉框 -->
          <el-select
            v-else-if="field.controlTypeCode === 'ControlType_Select'"
            v-model="internalFormData[field.field]"
            :placeholder="t('message.selectPlaceholder', { field: field.columnName || field.field })"
            clearable
            style="width: 100%"
          >
            <el-option
              v-for="item in getDataSourceItems(field)"
              :key="item.value"
              :label="item.label"
              :value="item.value"
            />
          </el-select>

          <!-- 多选下拉框 -->
          <el-select
            v-else-if="field.controlTypeCode === 'ControlType_MultiSelect'"
            v-model="internalFormData[field.field]"
            :placeholder="t('message.selectPlaceholder', { field: field.columnName || field.field })"
            clearable
            multiple
            style="width: 100%"
          >
            <el-option
              v-for="item in getDataSourceItems(field)"
              :key="item.value"
              :label="item.label"
              :value="item.value"
            />
          </el-select>

          <!-- 树形下拉 / 树形多选 -->
          <TreeSelectInput
            v-else-if="field.controlTypeCode === 'ControlType_TreeSelect' || field.controlTypeCode === 'ControlType_MultiTreeSelect'"
            v-model="internalFormData[field.field]"
            :options="getDataSourceItems(field)"
            :multiple="field.controlTypeCode === 'ControlType_MultiTreeSelect'"
            :check-strictly="field.treeCheckStrictly"
            :default-expand-all="field.treeDefaultExpandAll"
            :disabled="field.isReadonly"
            :placeholder="t('message.selectPlaceholder', { field: field.columnName || field.field })"
          />

          <!-- 数字输入框 -->
          <el-input-number
            v-else-if="field.controlTypeCode === 'ControlType_Number'"
            v-model="internalFormData[field.field]"
            :placeholder="t('message.inputPlaceholder', { field: field.columnName || field.field })"
            style="width: 100%"
          />

          <!-- 颜色选择 -->
          <ColorFieldInput
            v-else-if="field.controlTypeCode === 'ControlType_Color'"
            v-model="internalFormData[field.field]"
            :disabled="field.isReadonly"
          />

          <!-- 布尔值 -->
          <el-switch
            v-else-if="field.controlTypeCode === 'ControlType_Boolean'"
            v-model="internalFormData[field.field]"
            :active-value="1"
            :inactive-value="0"
          />

          <div v-else-if="field.controlTypeCode === 'ControlType_ImageUpload'">
            <el-input v-model="internalFormData[field.field]" clearable :placeholder="sysText('图片路径')" />
            <el-upload :auto-upload="false" :show-file-list="false" accept="image/*"
              :disabled="uploading" :on-change="(file: UploadFile) => uploadImage(field.field, file.raw)">
              <el-button icon="Upload" :loading="uploading">{{ sysText('上传图片') }}</el-button>
            </el-upload>
          </div>

          <!-- 密码框 -->
          <el-input
            v-else-if="field.controlTypeCode === 'ControlType_Password'"
            v-model="internalFormData[field.field]"
            type="password"
            show-password
            :placeholder="t('message.inputPlaceholder', { field: field.columnName || field.field })"
            clearable
          />

          <!-- 多行文本 -->
          <el-input
            v-else-if="field.controlTypeCode === 'ControlType_MultiLineText'"
            v-model="internalFormData[field.field]"
            type="textarea"
            :rows="3"
            :placeholder="t('message.inputPlaceholder', { field: field.columnName || field.field })"
          />

          <el-switch
            v-else-if="field.switchFlagField && String(config?.selectedData?.[0]?.[field.switchFlagField]) === '1'"
            v-model="internalFormData[field.field]"
            active-value="1"
            inactive-value="0"
            :disabled="field.isReadonly"
          />

          <!-- 默认文本框 -->
          <el-input
            v-else
            :readonly="field.isReadonly"
            v-model="internalFormData[field.field]"
            :placeholder="t('message.inputPlaceholder', { field: field.columnName || field.field })"
            clearable
          />
          <FieldRemark :text="field.remark" />
        </el-form-item>
      </template>
    </el-form>

    <template #footer>
      <el-button class="wms-btn wms-btn--outline" icon="Close" @click="handleClose">{{ t('common.cancel') }}</el-button>
      <el-button class="wms-btn wms-btn--solid" icon="Check" type="primary" :disabled="uploading" :loading="submitting" @click="handleSubmit">{{ t('common.confirm') }}</el-button>
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
import FieldRemark from '@/modules/system/components/FieldRemark.vue'
import { sysText } from '@/locales/systemText'
import { showFailure } from '@/utils/requestError'
import { buttonFormRules } from '@/modules/system/composables/buttonFormRules'
import { uploadGeneralImage } from '@/api/upload'
import type { UploadFile } from 'element-plus'
import { computed, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import type { ButtonConfig, ButtonFormFieldConfig, DataSourceItem } from '@/modules/system/api/menu'
import { menuApi } from '@/modules/system/api/menu'
import { buildButtonDataSourceCacheKey, isSqlDataSource } from '@/utils/lowCodeHelpers'
import ColorFieldInput from '@/modules/system/components/ColorFieldInput.vue'
import TreeSelectInput from '@/modules/system/components/TreeSelectInput.vue'

import { useI18n } from 'vue-i18n'

const { t, locale } = useI18n()

interface Props {
  modelValue: boolean
  submitting?: boolean
  config: {
    button: ButtonConfig
    menuId: string
    detailTableIndex?: number
    parentButtonCode?: string
    selectedData: any[] | null
    isBatchMode?: boolean
    title: string
    fieldLabels?: Record<string, { label?: Record<string, string> }>
    submitText: string
  } | null
  formData?: Record<string, any>
  parentData?: Record<string, any>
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
    if (!Array.isArray(parsed)) return []
    return parsed.map((field: ButtonFormFieldConfig) => {
      const label = props.config?.fieldLabels?.[field.field]?.label
      return { ...field, columnName: label?.[locale.value] || label?.['zh-CN'] || field.columnName }
    })
  } catch {
    return []
  }
})

// 构建表单验证规则
const formRules = computed(() => buttonFormRules(formFields.value))

// 数据源缓存（按完整按钮身份 + 作用域 + 字段名隔离）
const dataSourceCache = ref<Record<string, DataSourceItem[]>>({})
const loadingDataSources = new Set<string>()

const getCurrentButtonCode = (): string | undefined => {
  return props.config?.button?.buttonCode || props.config?.button?.typeCode || undefined
}

const getDataSourceCacheKey = (fieldName: string): string => {
  return buildButtonDataSourceCacheKey({
    menuId: props.config?.menuId,
    parentButtonCode: props.config?.parentButtonCode,
    detailTableIndex: props.config?.detailTableIndex,
    buttonCode: getCurrentButtonCode(),
    field: fieldName
  })
}

// 获取数据源选项
const getDataSourceItems = (field: ButtonFormFieldConfig): DataSourceItem[] => {
  const dataSource = field.dataSource
  if (!dataSource || !field.field) return []
  const cacheKey = getDataSourceCacheKey(field.field)
  if (dataSourceCache.value[cacheKey]) {
    return dataSourceCache.value[cacheKey]
  }
  if (!isSqlDataSource(dataSource)) {
    return []
  }
  loadDataSource(field)
  return []
}

const loadDataSource = async (field: ButtonFormFieldConfig, force = false) => {
  if (!field.field || !isSqlDataSource(field.dataSource)) return
  const menuId = props.config?.menuId
  if (!menuId) return
  const cacheKey = getDataSourceCacheKey(field.field)
  if ((!force && dataSourceCache.value[cacheKey]) || loadingDataSources.has(cacheKey)) return
  loadingDataSources.add(cacheKey)
  try {
    const response = await menuApi.queryDataSource({
      menuId,
      columnField: field.field,
      buttonCode: getCurrentButtonCode(),
      detailTableIndex: props.config?.detailTableIndex,
      parentButtonCode: props.config?.parentButtonCode,
      ...(props.parentData ? { parentData: props.parentData } : {})
    })
    dataSourceCache.value[cacheKey] = (response as any).data || response
  } catch (error) {
    console.error('加载数据源失败:', error)
  } finally {
    loadingDataSources.delete(cacheKey)
  }
}

// 初始化时预加载数据源
watch(() => props.config, (newConfig) => {
  if (newConfig) {
    formFields.value.forEach(field => {
      if (isSqlDataSource(field.dataSource) && field.field) {
        const cacheKey = getDataSourceCacheKey(field.field)
        if (!dataSourceCache.value[cacheKey]) {
          loadDataSource(field)
        }
      }
    })
  }
}, { immediate: true })

// 对话框打开时初始化表单数据
const handleDialogOpen = () => {
  const fields = formFields.value
  internalFormData.value = {}

  fields.forEach((field: any) => {
    if (isSqlDataSource(field.dataSource) && field.field) {
      loadDataSource(field, true)
    }
    const selected = props.config?.selectedData
    const row = selected?.length === 1 ? selected[0] : undefined
    if (field.prefillFromSelection && row && row[field.field] != null) {
      const value = row[field.field]
      internalFormData.value[field.field] = (field.controlTypeCode === 'ControlType_MultiSelect' || field.controlTypeCode === 'ControlType_MultiTreeSelect')
        ? String(value).split(',').map((v: string) => v.trim()).filter(Boolean)
        : (field.controlTypeCode === 'ControlType_Select' || field.controlTypeCode === 'ControlType_TreeSelect')
          ? String(value)
          : value
    } else if (field.controlTypeCode === 'ControlType_Boolean') {
      internalFormData.value[field.field] = 0
    } else if (field.controlTypeCode === 'ControlType_MultiSelect' || field.controlTypeCode === 'ControlType_MultiTreeSelect') {
      internalFormData.value[field.field] = []
    } else {
      internalFormData.value[field.field] = ''
    }
  })
}

const formRef = ref()
const uploading = ref(false)

async function uploadImage(key: string, file?: File) {
  if (!file || uploading.value) return
  const target = internalFormData.value
  uploading.value = true
  try {
    const { url } = await uploadGeneralImage(file)
    target[key] = url
  } catch (error) {
    showFailure(error, sysText('图片上传失败'))
  } finally {
    uploading.value = false
  }
}

const handleClose = () => {
  visible.value = false
}

const handleSubmit = async () => {
  try {
    await formRef.value?.validate()
    // 发出提交事件，传递内部表单数据
    const values = { ...internalFormData.value }
    for (const field of formFields.value) {
      if (field.submitAsCsv && Array.isArray(values[field.field])) {
        values[field.field] = values[field.field].join(',')
      }
    }
    emit('submit', values)
  } catch (error) {
    ElMessage.warning(t('message.checkForm'))
  }
}
</script>
