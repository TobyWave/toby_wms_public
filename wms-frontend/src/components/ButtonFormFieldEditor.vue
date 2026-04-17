<template>
  <div class="button-form-field-editor">
    <div class="column-actions">
      <el-space wrap>
        <el-button type="success" size="small" @click="copyFromColumnConfig">
          <el-icon><DocumentCopy /></el-icon>
          从列配置复制
        </el-button>
        <el-button type="primary" size="small" @click="addField">
          <el-icon><Plus /></el-icon>
          添加字段
        </el-button>
        <el-button type="warning" size="small" @click="clearFields" :disabled="fields.length === 0">
          <el-icon><Delete /></el-icon>
          清空字段
        </el-button>
      </el-space>
      <span class="column-count">共 {{ fields.length }} 个字段</span>
    </div>

    <el-table :data="fields" border max-height="400" class="column-table">
      <el-table-column label="字段名" width="200">
        <template #default="{ row }">
          <el-input v-model="row.field" placeholder="字段名" size="small" />
        </template>
      </el-table-column>
      <el-table-column label="列名" width="200">
        <template #default="{ row }">
          <el-input v-model="row.columnName" placeholder="列名" size="small" />
        </template>
      </el-table-column>
      <el-table-column label="控件类型" width="140">
        <template #default="{ row }">
          <el-select v-model="row.controlTypeCode" placeholder="选择" size="small">
            <el-option label="文本框" value="TextBox" />
            <el-option label="密码框" value="PasswordBox" />
            <el-option label="数字框" value="NumberBox" />
            <el-option label="日期" value="DatePicker" />
            <el-option label="日期时间" value="DateTimePicker" />
            <el-option label="下拉框" value="DropDownList" />
            <el-option label="多行文本" value="TextArea" />
            <el-option label="复选框" value="CheckBox" />
            <el-option label="单选框" value="RadioButton" />
          </el-select>
        </template>
      </el-table-column>
      <el-table-column label="数据源" width="160">
        <template #default="{ row }">
          <el-button type="primary" link size="small" @click="openDataSourceDialog(row)">
            <el-icon><Operation /></el-icon>
            配置
          </el-button>
          <el-tag v-if="hasDataSource(row)" type="success" size="small">已配置</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="验证规则" width="160">
        <template #default="{ row }">
          <el-button type="primary" link size="small" @click="openValidationDialog(row)">
            <el-icon><Operation /></el-icon>
            配置
          </el-button>
          <el-tag v-if="hasValidationRules(row)" type="success" size="small">已配置</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="表单属性" width="160">
        <template #default="{ row }">
          <el-checkbox v-model="row.isHidden" size="small">隐藏</el-checkbox>
          <el-checkbox v-model="row.isReadonly" size="small">只读</el-checkbox>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="130" fixed="right" align="center">
        <template #default="{ $index }">
          <el-button-group class="operation-buttons">
            <el-button type="primary" link size="small" @click="moveUpField($index)" :disabled="$index === 0">
              <el-icon><Top /></el-icon>
            </el-button>
            <el-button type="primary" link size="small" @click="moveDownField($index)" :disabled="$index === fields.length - 1">
              <el-icon><Bottom /></el-icon>
            </el-button>
            <el-button type="danger" link size="small" @click="removeField($index)">
              <el-icon><Delete /></el-icon>
            </el-button>
          </el-button-group>
        </template>
      </el-table-column>
    </el-table>

    <!-- 验证规则配置对话框 -->
    <el-dialog
      v-model="validationDialogVisible"
      title="验证规则配置"
      width="800px"
      :close-on-click-modal="false"
    >
      <el-form :model="validationForm" label-width="140px" class="validation-form">
        <el-form-item label="字段名称">
          <el-input v-model="currentColumnField" disabled />
        </el-form-item>

        <el-divider content-position="left">基础验证规则</el-divider>

        <el-form-item label="必填">
          <el-switch v-model="validationForm.required" />
          <el-input
            v-if="validationForm.required"
            v-model="validationForm.requiredMessage"
            placeholder="必填提示消息，如：此项为必填项"
            style="width: 300px; margin-left: 12px;"
          />
        </el-form-item>

        <el-form-item label="字符串：最大长度">
          <el-input-number
            v-model="validationForm.maxLength"
            :min="0"
            :max="10000"
            placeholder="不限制"
            style="width: 150px;"
          />
          <el-input
            v-if="validationForm.maxLength !== undefined && validationForm.maxLength !== null"
            v-model="validationForm.maxLengthMessage"
            placeholder="提示消息，如：长度不能超过{0}个字符"
            style="width: 350px; margin-left: 12px;"
          />
        </el-form-item>

        <el-form-item label="字符串：最小长度">
          <el-input-number
            v-model="validationForm.minLength"
            :min="0"
            :max="10000"
            placeholder="不限制"
            style="width: 150px;"
          />
          <el-input
            v-if="validationForm.minLength !== undefined && validationForm.minLength !== null"
            v-model="validationForm.minLengthMessage"
            placeholder="提示消息，如：长度不能少于{0}个字符"
            style="width: 350px; margin-left: 12px;"
          />
        </el-form-item>

        <el-form-item label="限制固定长度">
          <el-input-number
            v-model="validationForm.exactLength"
            :min="0"
            :max="10000"
            placeholder="不限制"
            style="width: 150px;"
          />
          <el-input
            v-if="validationForm.exactLength !== undefined && validationForm.exactLength !== null"
            v-model="validationForm.exactLengthMessage"
            placeholder="提示消息，如：长度必须为{0}个字符"
            style="width: 350px; margin-left: 12px;"
          />
        </el-form-item>

        <el-divider content-position="left">数值验证规则</el-divider>

        <el-form-item label="数值：最大值">
          <el-input-number
            v-model="validationForm.maxValue"
            placeholder="不限制"
            style="width: 150px;"
          />
          <el-input
            v-if="validationForm.maxValue !== undefined && validationForm.maxValue !== null"
            v-model="validationForm.maxValueMessage"
            placeholder="提示消息，如：值不能大于{0}"
            style="width: 350px; margin-left: 12px;"
          />
        </el-form-item>

        <el-form-item label="数值：最小值">
          <el-input-number
            v-model="validationForm.minValue"
            placeholder="不限制"
            style="width: 150px;"
          />
          <el-input
            v-if="validationForm.minValue !== undefined && validationForm.minValue !== null"
            v-model="validationForm.minValueMessage"
            placeholder="提示消息，如：值不能小于{0}"
            style="width: 350px; margin-left: 12px;"
          />
        </el-form-item>

        <el-divider content-position="left">正则表达式验证</el-divider>

        <el-form-item label="正则表达式">
          <el-input
            v-model="validationForm.pattern"
            placeholder="例如：^[1-9]\\d*$ 或 ^\\w+([-+.]\\w+)*@\\w+([-.]\\w+)*\\.\\w+([-.]\\w+)*$"
            style="width: 500px;"
          />
        </el-form-item>

        <el-form-item label="正则提示消息">
          <el-input
            v-model="validationForm.patternMessage"
            placeholder="正则验证失败时的提示消息"
            style="width: 500px;"
          />
        </el-form-item>

        <el-divider content-position="left">常用正则表达式</el-divider>

        <el-form-item label="快速选择">
          <el-space wrap>
            <el-button size="small" @click="applyPattern('email', '^[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}$', '请输入有效的邮箱地址')">
              邮箱
            </el-button>
            <el-button size="small" @click="applyPattern('phone', '^1[3-9]\\d{9}$', '请输入有效的手机号码')">
              手机号
            </el-button>
            <el-button size="small" @click="applyPattern('idCard', '^[1-9]\\d{5}(18|19|20)\\d{2}(0[1-9]|1[0-2])(0[1-9]|[12]\\d|3[01])\\d{3}[\\dXx]$', '请输入有效的身份证号')">
              身份证
            </el-button>
            <el-button size="small" @click="applyPattern('number', '^-?\\d+(\\.\\d+)?$', '请输入有效的数字')">
              数字
            </el-button>
            <el-button size="small" @click="applyPattern('positiveInteger', '^[1-9]\\d*$', '请输入正整数')">
              正整数
            </el-button>
            <el-button size="small" @click="applyPattern('url', '^(https?|ftp)://[^\\s/$.?#].[^\\s]*$', '请输入有效的URL地址')">
              URL
            </el-button>
            <el-button size="small" @click="applyPattern('ip', '^((25[0-5]|2[0-4]\\d|[01]?\\d\\d?)\\.){3}(25[0-5]|2[0-4]\\d|[01]?\\d\\d?)$', '请输入有效的IP地址')">
              IP地址
            </el-button>
            <el-button size="small" @click="applyPattern('chinese', '^[\\u4e00-\\u9fa5]+$', '请输入中文字符')">
              中文
            </el-button>
            <el-button size="small" @click="applyPattern('username', '^[a-zA-Z][a-zA-Z0-9_]{4,19}$', '用户名必须以字母开头，5-20位字母数字下划线')">
              用户名
            </el-button>
            <el-button size="small" @click="applyPattern('password', '^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[@$!%*?&])[A-Za-z\\d@$!%*?&]{8,}$', '密码必须包含大小写字母、数字和特殊字符，至少8位')">
              强密码
            </el-button>
          </el-space>
        </el-form-item>
      </el-form>

      <template #footer>
        <el-space>
          <el-button @click="validationDialogVisible = false">取消</el-button>
          <el-button type="danger" @click="clearValidationRules">清空规则</el-button>
          <el-button type="primary" @click="saveValidationRules">保存</el-button>
        </el-space>
      </template>
    </el-dialog>

    <!-- 数据源配置对话框 -->
    <el-dialog
      v-model="dataSourceDialogVisible"
      title="数据源配置"
      width="800px"
      :close-on-click-modal="false"
    >
      <el-form :model="dataSourceForm" label-width="140px" class="data-source-form">
        <el-form-item label="字段名称">
          <el-input v-model="currentColumnField" disabled />
        </el-form-item>

        <el-divider content-position="left">数据源类型</el-divider>

        <el-form-item label="数据源类型">
          <el-radio-group v-model="dataSourceForm.type" @change="onDataSourceTypeChange">
            <el-radio value="dict">数据字典</el-radio>
            <el-radio value="sql">SQL查询</el-radio>
          </el-radio-group>
        </el-form-item>

        <!-- 数据字典配置 -->
        <template v-if="dataSourceForm.type === 'dict'">
          <el-form-item label="选择字典">
            <el-select
              v-model="dataSourceForm.dictTypeId"
              placeholder="请选择数据字典"
              filterable
              style="width: 100%"
              @change="onDictTypeChange"
            >
              <el-option
                v-for="dict in dictTypes"
                :key="dict.id"
                :label="`${dict.dictName} (${dict.dictCode})`"
                :value="dict.id"
              />
            </el-select>
          </el-form-item>

          <el-form-item label="字典项预览" v-if="dictItems.length > 0">
            <el-table :data="dictItems" border stripe style="width: 100%" max-height="300px">
              <el-table-column prop="itemCode" label="编码" width="120" />
              <el-table-column prop="itemName" label="名称" width="120" />
              <el-table-column prop="itemValue" label="值" width="120" />
            </el-table>
          </el-form-item>
        </template>

        <!-- SQL查询配置 -->
        <template v-if="dataSourceForm.type === 'sql'">
          <el-form-item label="SQL语句">
            <el-input
              v-model="dataSourceForm.sql"
              type="textarea"
              :rows="5"
              placeholder="请输入SQL查询语句，如: SELECT id AS value, name AS label FROM sys_table WHERE deleted = 0"
            />
            <div class="form-tip">
              <p>说明: SQL查询需要返回两列:</p>
              <ul>
                <li>第一列作为 value (值)</li>
                <li>第二列作为 label (显示文本)</li>
                <li>示例: SELECT id AS value, name AS label FROM sys_table</li>
              </ul>
            </div>
          </el-form-item>
        </template>
      </el-form>

      <template #footer>
        <el-space>
          <el-button @click="dataSourceDialogVisible = false">取消</el-button>
          <el-button type="danger" @click="clearDataSource">清空</el-button>
          <el-button type="primary" @click="saveDataSource">保存</el-button>
        </el-space>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  DocumentCopy,
  Plus,
  Delete,
  Top,
  Bottom,
  Operation
} from '@element-plus/icons-vue'
import type { ButtonFormFieldConfig } from '@/modules/system/api/menu'
import type { ColumnConfig } from '@/modules/system/api/menu'

interface Props {
  modelValue: string // JSON字符串
  columnList?: ColumnConfig[] // 全局列配置（用于复制）
  buttonTypeCode?: string // 按钮类型（用于过滤isReadonly/isHidden）
}

interface Emits {
  (e: 'update:modelValue', value: string): void
}

const props = defineProps<Props>()
const emit = defineEmits<Emits>()

// Field list
const fields = ref<ButtonFormFieldConfig[]>([])

// Data source dialog
const dataSourceDialogVisible = ref(false)
const currentColumnField = ref('')
const currentEditingField = ref<ButtonFormFieldConfig | null>(null)
const dataSourceForm = reactive({
  type: 'dict', // dict 或 sql
  dictTypeId: null as string | null,
  sql: ''
})
const dictTypes = ref<any[]>([])
const dictItems = ref<any[]>([])

// Validation dialog
const validationDialogVisible = ref(false)
const validationForm = reactive({
  required: false,
  requiredMessage: '',
  maxLength: null as number | null,
  maxLengthMessage: '',
  minLength: null as number | null,
  minLengthMessage: '',
  exactLength: null as number | null,
  exactLengthMessage: '',
  maxValue: null as number | null,
  maxValueMessage: '',
  minValue: null as number | null,
  minValueMessage: '',
  pattern: '',
  patternMessage: ''
})

// Initialize from JSON string
watch(
  () => props.modelValue,
  (newValue, oldValue) => {
    // 当 modelValue 变化时，重新解析
    // 检查是否真的发生了变化（避免重复解析）
    if (newValue !== oldValue) {
      if (newValue && newValue.trim() !== '') {
        try {
          const parsed = JSON.parse(newValue)
          if (Array.isArray(parsed)) {
            fields.value = parsed
          } else {
            fields.value = []
          }
        } catch (e) {
          console.error('解析表单字段配置失败:', e)
          fields.value = []
        }
      } else {
        fields.value = []
      }
    }
  },
  { immediate: true }
)

// Watch changes and emit
watch(
  fields,
  (newFields) => {
    const validFields = newFields.filter(f => f.field && f.field.trim() !== '')
    const jsonValue = validFields.length > 0
      ? JSON.stringify(validFields, null, 2)
      : ''
    emit('update:modelValue', jsonValue)
  },
  { deep: true }
)

/**
 * Check if field has data source
 */
function hasDataSource(field: ButtonFormFieldConfig): boolean {
  return !!(field.dataSource && field.dataSource.trim() !== '')
}

/**
 * Check if field has validation rules
 */
function hasValidationRules(field: ButtonFormFieldConfig): boolean {
  if (!field.validationRules || typeof field.validationRules !== 'object') {
    return false
  }
  // Check if validation rules object has any properties
  return Object.keys(field.validationRules).length > 0
}

/**
 * Open data source dialog
 */
async function openDataSourceDialog(field: ButtonFormFieldConfig) {
  currentEditingField.value = field
  currentColumnField.value = field.field || '未命名字段'

  // 加载数据字典列表
  try {
    const { dictApi } = await import('@/modules/system/api/dict')
    const data = await dictApi.getAllDictTypes() as any
    dictTypes.value = data
  } catch (error) {
    ElMessage.error('加载数据字典失败')
  }

  // 解析已有的数据源配置
  const dataSource = field.dataSource || ''
  if (dataSource.startsWith('DIC:')) {
    // 数据字典类型
    const dictId = dataSource.substring(4)
    dataSourceForm.type = 'dict'
    dataSourceForm.dictTypeId = dictId
    dataSourceForm.sql = ''
    // 加载字典项
    await loadDictItems(dictId)
  } else if (dataSource.trim() !== '') {
    // SQL类型
    dataSourceForm.type = 'sql'
    dataSourceForm.dictTypeId = null
    dataSourceForm.sql = dataSource
  } else {
    // 默认状态
    dataSourceForm.type = 'dict'
    dataSourceForm.dictTypeId = null
    dataSourceForm.sql = ''
    dictItems.value = []
  }

  dataSourceDialogVisible.value = true
}

/**
 * Load dictionary items
 */
async function loadDictItems(dictId: string) {
  try {
    const { dictApi } = await import('@/modules/system/api/dict')
    const response = await dictApi.getDictItemsByTypeId(dictId)
    dictItems.value = response?.data || response || []
  } catch (error) {
    console.error('加载字典项失败:', error)
    dictItems.value = []
  }
}

/**
 * Data source type change handler
 */
function onDataSourceTypeChange() {
  if (dataSourceForm.type === 'sql') {
    dataSourceForm.dictTypeId = null
    dictItems.value = []
  } else {
    dataSourceForm.sql = ''
  }
}

/**
 * Dictionary type change handler
 */
async function onDictTypeChange() {
  if (dataSourceForm.dictTypeId) {
    await loadDictItems(dataSourceForm.dictTypeId)
  } else {
    dictItems.value = []
  }
}

/**
 * Save data source
 */
function saveDataSource() {
  if (!currentEditingField.value) return

  if (dataSourceForm.type === 'dict') {
    if (dataSourceForm.dictTypeId) {
      currentEditingField.value.dataSource = `DIC:${dataSourceForm.dictTypeId}`
    } else {
      currentEditingField.value.dataSource = ''
    }
  } else {
    currentEditingField.value.dataSource = dataSourceForm.sql
  }

  dataSourceDialogVisible.value = false
  ElMessage.success('数据源配置已保存')
}

/**
 * Clear data source
 */
function clearDataSource() {
  if (currentEditingField.value) {
    currentEditingField.value.dataSource = ''
  }
  dataSourceForm.type = 'dict'
  dataSourceForm.dictTypeId = null
  dataSourceForm.sql = ''
  dictItems.value = []
}

/**
 * Open validation dialog
 */
function openValidationDialog(field: ButtonFormFieldConfig) {
  currentEditingField.value = field
  currentColumnField.value = field.field || '未命名字段'

  // 从当前字段的 validationRules 中读取已有配置
  const rules = (typeof field.validationRules === 'object' ? field.validationRules : {}) as Record<string, any>

  // 重置表单
  Object.assign(validationForm, {
    required: rules.required || false,
    requiredMessage: rules.requiredMessage || '',
    maxLength: rules.maxLength !== undefined ? rules.maxLength : null,
    maxLengthMessage: rules.maxLengthMessage || '',
    minLength: rules.minLength !== undefined ? rules.minLength : null,
    minLengthMessage: rules.minLengthMessage || '',
    exactLength: rules.exactLength !== undefined ? rules.exactLength : null,
    exactLengthMessage: rules.exactLengthMessage || '',
    maxValue: rules.maxValue !== undefined ? rules.maxValue : null,
    maxValueMessage: rules.maxValueMessage || '',
    minValue: rules.minValue !== undefined ? rules.minValue : null,
    minValueMessage: rules.minValueMessage || '',
    pattern: rules.pattern || '',
    patternMessage: rules.patternMessage || ''
  })

  validationDialogVisible.value = true
}

/**
 * Apply pattern (快速选择正则表达式)
 */
function applyPattern(_type: string, pattern: string, message: string) {
  validationForm.pattern = pattern
  validationForm.patternMessage = message
}

/**
 * Save validation rules
 */
function saveValidationRules() {
  if (!currentEditingField.value) return

  const rules: any = {}

  if (validationForm.required) {
    rules.required = true
    rules.requiredMessage = validationForm.requiredMessage
  }

  if (validationForm.maxLength !== undefined && validationForm.maxLength !== null) {
    rules.maxLength = validationForm.maxLength
    rules.maxLengthMessage = validationForm.maxLengthMessage
  }

  if (validationForm.minLength !== undefined && validationForm.minLength !== null) {
    rules.minLength = validationForm.minLength
    rules.minLengthMessage = validationForm.minLengthMessage
  }

  if (validationForm.exactLength !== undefined && validationForm.exactLength !== null) {
    rules.exactLength = validationForm.exactLength
    rules.exactLengthMessage = validationForm.exactLengthMessage
  }

  if (validationForm.maxValue !== undefined && validationForm.maxValue !== null) {
    rules.maxValue = validationForm.maxValue
    rules.maxValueMessage = validationForm.maxValueMessage
  }

  if (validationForm.minValue !== undefined && validationForm.minValue !== null) {
    rules.minValue = validationForm.minValue
    rules.minValueMessage = validationForm.minValueMessage
  }

  if (validationForm.pattern) {
    rules.pattern = validationForm.pattern
    rules.patternMessage = validationForm.patternMessage
  }

  currentEditingField.value.validationRules = Object.keys(rules).length > 0 ? rules : undefined

  validationDialogVisible.value = false
  ElMessage.success('验证规则已保存')
}

/**
 * Clear validation rules
 */
function clearValidationRules() {
  Object.assign(validationForm, {
    required: false,
    requiredMessage: '',
    maxLength: null,
    maxLengthMessage: '',
    minLength: null,
    minLengthMessage: '',
    exactLength: null,
    exactLengthMessage: '',
    maxValue: null,
    maxValueMessage: '',
    minValue: null,
    minValueMessage: '',
    pattern: '',
    patternMessage: ''
  })

  if (currentEditingField.value) {
    currentEditingField.value.validationRules = undefined
  }

  ElMessage.success('已清空验证规则')
}

/**
 * Copy from column configuration
 */
function copyFromColumnConfig() {
  if (!props.columnList || props.columnList.length === 0) {
    ElMessage.warning('没有可用的列配置')
    return
  }

  // Find primary key
  const primaryKeyColumn = props.columnList.find(col => col.isPrimaryKey === true)
  const primaryKeyField = primaryKeyColumn?.field || 'id'

  // Filter based on button type
  const filteredColumns = props.columnList.filter(col => {
    const hasField = col.field && col.field.trim() !== ''
    const isPrimaryKey = hasField && col.field.toLowerCase() === primaryKeyField.toLowerCase()

    // 新增按钮: 包含主键字段和非隐藏的字段
    if (props.buttonTypeCode === 'ButtonType_AddButton') {
      // 主键字段总是包含
      if (isPrimaryKey) {
        return true
      }
      // 其他字段: 未设置表单隐藏的字段
      return hasField && col.isReadonly !== true && col.isHidden !== true
    }
    // 编辑按钮: 包含主键字段和非隐藏的字段
    else if (props.buttonTypeCode === 'ButtonType_EditButton') {
      // 主键字段总是包含
      if (isPrimaryKey) {
        return true
      }
      // 其他字段: 未设置表单隐藏的字段
      return hasField && col.isReadonly !== true && col.isHidden !== true
    }

    // 其他按钮类型: 包含所有非隐藏字段
    return hasField && col.isHidden !== true
  })

  if (filteredColumns.length === 0) {
    ElMessage.warning('没有找到符合条件的列配置')
    return
  }

  // 控件类型映射：从列配置的控件类型映射到按钮表单字段的控件类型
  const controlTypeMap: Record<string, string> = {
    'ControlType_String': 'TextBox',
    'ControlType_Number': 'NumberBox',
    'ControlType_Boolean': 'CheckBox',
    'ControlType_Date': 'DatePicker',
    'ControlType_DateTime': 'DateTimePicker',
    'ControlType_Select': 'DropDownList',
    'ControlType_MultiSelect': 'DropDownList',
    'ControlType_FileUpload': 'TextBox',
    'ControlType_ImageUpload': 'TextBox',
    'TextBox': 'TextBox',
    'PasswordBox': 'PasswordBox',
    'NumberBox': 'NumberBox',
    'DatePicker': 'DatePicker',
    'DateTimePicker': 'DateTimePicker',
    'DropDownList': 'DropDownList',
    'TextArea': 'TextArea',
    'CheckBox': 'CheckBox',
    'RadioButton': 'RadioButton'
  }

  // Convert to ButtonFormFieldConfig
  fields.value = filteredColumns.map(col => {
    return {
      field: col.field,
      columnName: col.columnName || col.field?.toUpperCase(),
      controlTypeCode: controlTypeMap[col.controlTypeCode || ''] || 'TextBox',
      dataSource: col.dataSource,
      validationRules: col.rules,
      // 映射: 列配置属性 → 按钮formFields属性
      isHidden: col.hiddenInForm || false,   // 表单隐藏
      isReadonly: col.isReadonly || false      // 只读
    }
  })

  ElMessage.success(`已复制 ${fields.value.length} 个字段配置`)
}

/**
 * Add new field
 */
function addField() {
  fields.value.push({
    field: '',
    columnName: '',
    controlTypeCode: 'TextBox',
    dataSource: '',
    isHidden: false,
    isReadonly: false
  })
}

/**
 * Clear all fields
 */
function clearFields() {
  ElMessageBox.confirm(
    '确定要清空所有字段配置吗？此操作不可恢复。',
    '清空字段',
    {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    }
  ).then(() => {
    fields.value = []
    ElMessage.success('已清空所有字段')
  }).catch(() => {
    // 用户取消
  })
}

/**
 * Remove field
 */
function removeField(index: number) {
  fields.value.splice(index, 1)
}

/**
 * Move field up
 */
function moveUpField(index: number) {
  if (index > 0) {
    const temp = fields.value[index]
    fields.value[index] = fields.value[index - 1]
    fields.value[index - 1] = temp
  }
}

/**
 * Move field down
 */
function moveDownField(index: number) {
  if (index < fields.value.length - 1) {
    const temp = fields.value[index]
    fields.value[index] = fields.value[index + 1]
    fields.value[index + 1] = temp
  }
}
</script>

<style scoped lang="scss">
.button-form-field-editor {
  .column-actions {
    display: flex;
    justify-content: space-between;
    align-items: center;
    margin-bottom: 12px;

    .column-count {
      color: var(--el-text-color-secondary);
      font-size: 13px;
    }
  }

  .column-table {
    width: 100%;
  }

  .operation-buttons {
    display: flex;
    gap: 4px;
  }

  .form-tip {
    margin-top: 8px;
    padding: 8px 12px;
    background-color: var(--el-fill-color-light);
    border-radius: 4px;
    font-size: 12px;
    color: var(--el-text-color-secondary);

    p {
      margin: 0 0 4px 0;
    }

    ul {
      margin: 4px 0 0 0;
      padding-left: 20px;

      li {
        margin: 2px 0;
      }
    }
  }
}
</style>
