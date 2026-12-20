<template>
  <div class="button-form-field-editor">
    <GuideLink topic="form" />
    <div class="column-actions">
      <el-space wrap>
        <el-button class="wms-btn wms-btn--business" size="small" @click="copyFromColumnConfig">
          <el-icon><DocumentCopy /></el-icon>
          {{ sysText('从列配置复制') }}
        </el-button>
        <el-button type="primary" size="small" @click="addField">
          <el-icon><Plus /></el-icon>
          {{ sysText('添加字段') }}
        </el-button>
        <el-button class="wms-btn wms-btn--danger" size="small" @click="clearFields" :disabled="fields.length === 0">
          <el-icon><Delete /></el-icon>
          {{ sysText('清空字段') }}
        </el-button>
      </el-space>
      <span class="column-count">{{ sysText('共') }} {{ fields.length }} {{ sysText('个字段') }}</span>
    </div>

    <div ref="tableWrap" class="column-table-wrap" :class="{ 'is-reordering': draggingFrom != null }">
    <el-table
      ref="tableRef"
      :data="fields"
      border
      max-height="400"
      class="column-table"
      :row-class-name="formRowClassName"
    >
      <el-table-column width="42" align="center" class-name="drag-column">
        <template #default="{ $index }">
          <button
            type="button"
            class="drag-handle"
            :title="sysText('拖动调整顺序')"
            :aria-label="sysText('拖动调整顺序')"
            @pointerdown="start($index, $event)"
          >⋮⋮</button>
        </template>
      </el-table-column>
      <el-table-column :label="sysText('字段名')" min-width="160">
        <template #default="{ row }">
          <el-input v-model="row.field" :placeholder="sysText('字段名')" size="small" />
        </template>
      </el-table-column>
      <el-table-column :label="sysText('列名')" min-width="160">
        <template #default="{ row }">
          <el-input v-model="row.columnName" :placeholder="sysText('列名')" size="small" />
        </template>
      </el-table-column>
      <el-table-column label="备注说明" min-width="180">
        <template #default="{ row }">
          <el-input v-model="row.remark" placeholder="可填值或字段用途" size="small" clearable />
        </template>
      </el-table-column>
      <el-table-column :label="sysText('控件类型')" width="140">
        <template #default="{ row }">
          <el-select v-model="row.controlTypeCode" :placeholder="sysText('选择')" size="small">
            <el-option :label="sysText('文本框')" value="ControlType_String" />
            <el-option :label="sysText('密码框')" value="ControlType_Password" />
            <el-option :label="sysText('数字框')" value="ControlType_Number" />
            <el-option :label="sysText('布尔值')" value="ControlType_Boolean" />
            <el-option :label="sysText('日期')" value="ControlType_Date" />
            <el-option :label="sysText('日期时间')" value="ControlType_DateTime" />
            <el-option :label="sysText('下拉框')" value="ControlType_Select" />
            <el-option :label="sysText('多选下拉')" value="ControlType_MultiSelect" />
            <el-option :label="sysText('树形下拉')" value="ControlType_TreeSelect" />
            <el-option :label="sysText('树形多选')" value="ControlType_MultiTreeSelect" />
            <el-option :label="sysText('文件上传')" value="ControlType_FileUpload" />
            <el-option :label="sysText('图片上传')" value="ControlType_ImageUpload" />
            <el-option :label="sysText('颜色选择')" value="ControlType_Color" />
          </el-select>
        </template>
      </el-table-column>
      <el-table-column :label="sysText('数据源')" width="140">
        <template #default="{ row }">
          <el-button type="primary" link size="small" @click="openDataSourceDialog(row)">
            <el-icon><Operation /></el-icon>
            {{ sysText('配置') }}
          </el-button>
          <el-tag v-if="hasDataSource(row)" type="success" size="small">{{ sysText('已配置') }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column :label="sysText('验证规则')" width="140">
        <template #default="{ row }">
          <el-button type="primary" link size="small" @click="openValidationDialog(row)">
            <el-icon><Operation /></el-icon>
            {{ sysText('配置') }}
          </el-button>
          <el-tag v-if="hasValidationRules(row)" type="success" size="small">{{ sysText('已配置') }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column :label="sysText('表单属性')" min-width="224" class-name="field-properties">
        <template #default="{ row }">
          <el-checkbox v-model="row.isHidden" size="small">{{ sysText('隐藏') }}</el-checkbox>
          <el-checkbox v-model="row.isReadonly" size="small">{{ sysText('只读') }}</el-checkbox>
          <el-checkbox v-model="row.prefillFromSelection" size="small">{{ sysText('选中行回填') }}</el-checkbox>
          <el-checkbox
            v-if="row.controlTypeCode === 'ControlType_MultiSelect' || row.controlTypeCode === 'ControlType_MultiTreeSelect'"
            v-model="row.submitAsCsv"
            size="small"
          >{{ sysText('逗号拼接') }}</el-checkbox>
        </template>
      </el-table-column>
      <el-table-column :label="sysText('操作')" width="76" fixed="right" align="center">
        <template #default="{ $index }">
          <el-button
            class="remove-field"
            type="danger"
            link
            :title="sysText('删除')"
            :aria-label="sysText('删除')"
            @click="removeField($index)"
          >
            <el-icon :size="20"><Delete /></el-icon>
          </el-button>
        </template>
      </el-table-column>
    </el-table>
    <div
      v-if="insertBefore != null"
      class="form-field-insert"
      :style="insertLineStyle"
    />
    </div>

    <!-- 验证规则配置对话框 -->
    <el-dialog
      v-model="validationDialogVisible"
      :title="sysText('验证规则配置')"
      width="800px"
      :close-on-click-modal="false"
    >
      <GuideLink topic="rules" />
      <el-form :model="validationForm" label-width="140px" class="validation-form">
        <el-form-item :label="sysText('字段名称')">
          <el-input v-model="currentColumnField" disabled />
        </el-form-item>

        <el-divider content-position="left">{{ sysText('基础验证规则') }}</el-divider>

        <el-form-item :label="sysText('必填')">
          <template #label="{ label: caption }"><GuideHint hint="rules">{{ caption }}</GuideHint></template>
          <el-switch v-model="validationForm.required" />
          <el-input
            v-if="validationForm.required"
            v-model="validationForm.requiredMessage"
            :placeholder="sysText('必填提示消息，如：此项为必填项')"
            style="width: 300px; margin-left: 12px;"
          />
        </el-form-item>

        <el-form-item :label="sysText('字符串：最大长度')">
          <template #label="{ label: caption }"><GuideHint hint="rules">{{ caption }}</GuideHint></template>
          <el-input-number
            v-model="validationForm.maxLength"
            :min="0"
            :max="10000"
            :placeholder="sysText('不限制')"
            style="width: 150px;"
          />
          <el-input
            v-if="validationForm.maxLength !== undefined && validationForm.maxLength !== null"
            v-model="validationForm.maxLengthMessage"
            :placeholder="sysText('提示消息，如：长度不能超过{0}个字符')"
            style="width: 350px; margin-left: 12px;"
          />
        </el-form-item>

        <el-form-item :label="sysText('字符串：最小长度')">
          <template #label="{ label: caption }"><GuideHint hint="rules">{{ caption }}</GuideHint></template>
          <el-input-number
            v-model="validationForm.minLength"
            :min="0"
            :max="10000"
            :placeholder="sysText('不限制')"
            style="width: 150px;"
          />
          <el-input
            v-if="validationForm.minLength !== undefined && validationForm.minLength !== null"
            v-model="validationForm.minLengthMessage"
            :placeholder="sysText('提示消息，如：长度不能少于{0}个字符')"
            style="width: 350px; margin-left: 12px;"
          />
        </el-form-item>

        <el-form-item :label="sysText('限制固定长度')">
          <template #label="{ label: caption }"><GuideHint hint="rules">{{ caption }}</GuideHint></template>
          <el-input-number
            v-model="validationForm.exactLength"
            :min="0"
            :max="10000"
            :placeholder="sysText('不限制')"
            style="width: 150px;"
          />
          <el-input
            v-if="validationForm.exactLength !== undefined && validationForm.exactLength !== null"
            v-model="validationForm.exactLengthMessage"
            :placeholder="sysText('提示消息，如：长度必须为{0}个字符')"
            style="width: 350px; margin-left: 12px;"
          />
        </el-form-item>

        <el-divider content-position="left">{{ sysText('数值验证规则') }}</el-divider>

        <el-form-item :label="sysText('数值：最大值')">
          <template #label="{ label: caption }"><GuideHint hint="rules">{{ caption }}</GuideHint></template>
          <el-input-number
            v-model="validationForm.maxValue"
            :placeholder="sysText('不限制')"
            style="width: 150px;"
          />
          <el-input
            v-if="validationForm.maxValue !== undefined && validationForm.maxValue !== null"
            v-model="validationForm.maxValueMessage"
            :placeholder="sysText('提示消息，如：值不能大于{0}')"
            style="width: 350px; margin-left: 12px;"
          />
        </el-form-item>

        <el-form-item :label="sysText('数值：最小值')">
          <template #label="{ label: caption }"><GuideHint hint="rules">{{ caption }}</GuideHint></template>
          <el-input-number
            v-model="validationForm.minValue"
            :placeholder="sysText('不限制')"
            style="width: 150px;"
          />
          <el-input
            v-if="validationForm.minValue !== undefined && validationForm.minValue !== null"
            v-model="validationForm.minValueMessage"
            :placeholder="sysText('提示消息，如：值不能小于{0}')"
            style="width: 350px; margin-left: 12px;"
          />
        </el-form-item>

        <el-divider content-position="left">{{ sysText('正则表达式验证') }}</el-divider>

        <el-form-item :label="sysText('正则表达式')">
          <template #label="{ label: caption }"><GuideHint hint="regex">{{ caption }}</GuideHint></template>
          <el-input
            v-model="validationForm.pattern"
            :placeholder="sysText('例如：^[1-9]\\\\d*$ 或 ^\\\\w+([-+.]\\\\w+)*@\\\\w+([-.]\\\\w+)*\\\\.\\\\w+([-.]\\\\w+)*$')"
            style="width: 500px;"
          />
        </el-form-item>

        <el-form-item :label="sysText('正则提示消息')">
          <template #label="{ label: caption }"><GuideHint hint="regex">{{ caption }}</GuideHint></template>
          <el-input
            v-model="validationForm.patternMessage"
            :placeholder="sysText('正则验证失败时的提示消息')"
            style="width: 500px;"
          />
        </el-form-item>

        <el-divider content-position="left">{{ sysText('常用正则表达式') }}</el-divider>

        <el-form-item :label="sysText('快速选择')">
          <template #label="{ label: caption }"><GuideHint hint="regex">{{ caption }}</GuideHint></template>
          <el-space wrap>
            <el-button icon="Message" size="small" @click="applyPattern('email', '^[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}$', sysText('请输入有效的邮箱地址'))">
              {{ sysText('邮箱') }}
            </el-button>
            <el-button icon="Iphone" size="small" @click="applyPattern('phone', '^1[3-9]\\d{9}$', sysText('请输入有效的手机号码'))">
              {{ sysText('手机号') }}
            </el-button>
            <el-button icon="Postcard" size="small" @click="applyPattern('idCard', '^[1-9]\\d{5}(18|19|20)\\d{2}(0[1-9]|1[0-2])(0[1-9]|[12]\\d|3[01])\\d{3}[\\dXx]$', sysText('请输入有效的身份证号'))">
              {{ sysText('身份证') }}
            </el-button>
            <el-button icon="DataAnalysis" size="small" @click="applyPattern('number', '^-?\\d+(\\.\\d+)?$', sysText('请输入有效的数字'))">
              {{ sysText('数字') }}
            </el-button>
            <el-button icon="DataAnalysis" size="small" @click="applyPattern('positiveInteger', '^[1-9]\\d*$', sysText('请输入正整数'))">
              {{ sysText('正整数') }}
            </el-button>
            <el-button icon="Link" size="small" @click="applyPattern('url', '^(https?|ftp)://[^\\s/$.?#].[^\\s]*$', sysText('请输入有效的URL地址'))">
              URL
            </el-button>
            <el-button icon="Monitor" size="small" @click="applyPattern('ip', '^((25[0-5]|2[0-4]\\d|[01]?\\d\\d?)\\.){3}(25[0-5]|2[0-4]\\d|[01]?\\d\\d?)$', sysText('请输入有效的IP地址'))">
              {{ sysText('IP地址') }}
            </el-button>
            <el-button icon="ChatLineSquare" size="small" @click="applyPattern('chinese', '^[\\u4e00-\\u9fa5]+$', sysText('请输入中文字符'))">
              {{ sysText('中文') }}
            </el-button>
            <el-button icon="User" size="small" @click="applyPattern('username', '^[a-zA-Z][a-zA-Z0-9_]{4,19}$', sysText('用户名必须以字母开头，5-20位字母数字下划线'))">
              {{ sysText('用户名') }}
            </el-button>
            <el-button icon="Lock" size="small" @click="applyPattern('password', '^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[@$!%*?&])[A-Za-z\\d@$!%*?&]{8,}$', sysText('密码必须包含大小写字母、数字和特殊字符，至少8位'))">
              {{ sysText('强密码') }}
            </el-button>
          </el-space>
        </el-form-item>
      </el-form>

      <template #footer>
        <el-space>
          <el-button icon="Close" @click="validationDialogVisible = false">{{ sysText('取消') }}</el-button>
          <el-button icon="Delete" type="danger" @click="clearValidationRules">{{ sysText('清空规则') }}</el-button>
          <el-button icon="Check" type="primary" @click="saveValidationRules">{{ sysText('保存') }}</el-button>
        </el-space>
      </template>
    </el-dialog>

    <!-- 数据源配置对话框 -->
    <el-dialog
      v-model="dataSourceDialogVisible"
      :title="sysText('数据源配置')"
      width="800px"
      :close-on-click-modal="false"
    >
      <GuideLink topic="options" />
      <el-form :model="dataSourceForm" label-width="140px" class="data-source-form">
        <el-form-item :label="sysText('字段名称')">
          <el-input v-model="currentColumnField" disabled />
        </el-form-item>

        <el-divider content-position="left">{{ sysText('数据源类型') }}</el-divider>

        <el-form-item :label="sysText('数据源类型')">
          <template #label="{ label: caption }"><GuideHint hint="options">{{ caption }}</GuideHint></template>
          <el-radio-group v-model="dataSourceForm.type" @change="onDataSourceTypeChange">
            <el-radio value="dict">{{ sysText('数据字典') }}</el-radio>
            <el-radio value="sql">{{ sysText('SQL查询') }}</el-radio>
          </el-radio-group>
        </el-form-item>

        <!-- 数据字典配置 -->
        <template v-if="dataSourceForm.type === 'dict'">
          <el-form-item :label="sysText('选择字典')">
            <template #label="{ label: caption }"><GuideHint hint="options">{{ caption }}</GuideHint></template>
            <el-select
              v-model="dataSourceForm.dictTypeId"
              :placeholder="sysText('请选择数据字典')"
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

          <el-form-item :label="sysText('字典项预览')" v-if="dictItems.length > 0">
            <template #label="{ label: caption }"><GuideHint hint="options">{{ caption }}</GuideHint></template>
            <el-table :data="dictItems" border stripe style="width: 100%" max-height="300px">
              <el-table-column prop="itemCode" :label="sysText('编码')" width="120" />
              <el-table-column prop="itemName" :label="sysText('名称')" width="120" />
              <el-table-column prop="itemValue" :label="sysText('值')" width="120" />
            </el-table>
          </el-form-item>
        </template>

        <!-- SQL查询配置 -->
        <template v-if="dataSourceForm.type === 'sql'">
          <template v-if="isTreeSelectControl(currentEditingField?.controlTypeCode)">
            <el-form-item :label="sysText('允许选父节点')">
              <template #label="{ label: caption }"><GuideHint hint="treeSelect">{{ caption }}</GuideHint></template>
              <el-switch v-model="dataSourceForm.treeCheckStrictly" />
              <span style="margin-left: 10px; color: var(--el-text-color-secondary); font-size: 12px;">
                {{ sysText('关闭时仅叶子节点可选，父节点作为级联分组展开') }}
              </span>
            </el-form-item>
            <el-form-item :label="sysText('默认展开')">
              <template #label="{ label: caption }"><GuideHint hint="treeSelect">{{ caption }}</GuideHint></template>
              <el-switch v-model="dataSourceForm.treeDefaultExpandAll" />
              <span style="margin-left: 10px; color: var(--el-text-color-secondary); font-size: 12px;">
                {{ sysText('关闭时默认折叠全部层级') }}
              </span>
            </el-form-item>
          </template>

          <el-form-item :label="sysText('SQL语句')">
            <template #label="{ label: caption }"><GuideHint hint="options">{{ caption }}</GuideHint></template>
            <el-input
              v-model="dataSourceForm.sql"
              type="textarea"
              :rows="5"
              :placeholder="isTreeSelectControl(currentEditingField?.controlTypeCode)
                ? sysText('请输入树形SQL，如: SELECT id AS value, name AS label, parent_id AS parentValue FROM sys_table')
                : sysText('请输入SQL查询语句，如: SELECT id AS value, name AS label FROM sys_table WHERE deleted = 0')"
            />
            <div v-if="isTreeSelectControl(currentEditingField?.controlTypeCode)" class="form-tip">
              <p>{{ sysText('说明: 树形下拉 SQL 需返回以下列（支持 UNION ALL 拼接父子表）:') }}</p>
              <ul>
                <li>{{ sysText('value: 节点唯一值；label: 显示文本') }}</li>
                <li>{{ sysText('parentValue: 父节点值（根节点填 0 或 NULL，兼容 parent_id / pid）') }}</li>
                <li>{{ sysText('disabled（可选）: 1 为禁用不可选，0 为可选') }}</li>
              </ul>
            </div>
            <div v-else class="form-tip">
              <p>{{ sysText('说明: SQL查询需要返回两列:') }}</p>
              <ul>
                <li>{{ sysText('第一列作为 value (值)') }}</li>
                <li>{{ sysText('第二列作为 label (显示文本)') }}</li>
                <li>{{ sysText('示例: SELECT id AS value, name AS label FROM sys_table') }}</li>
              </ul>
            </div>
          </el-form-item>
        </template>
      </el-form>

      <template #footer>
        <el-space>
          <el-button icon="Close" @click="dataSourceDialogVisible = false">{{ sysText('取消') }}</el-button>
          <el-button icon="Delete" type="danger" @click="clearDataSource">{{ sysText('清空') }}</el-button>
          <el-button icon="Check" type="primary" @click="saveDataSource">{{ sysText('保存') }}</el-button>
        </el-space>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import GuideHint from '@/modules/system/views/menu/editor/GuideHint.vue'
import GuideLink from '@/modules/system/views/menu/editor/GuideLink.vue'
import { sysText } from '@/locales/systemText'
import { showFailure } from '@/utils/requestError'
import { computed, nextTick, onBeforeUnmount, onMounted, ref, reactive, watch } from 'vue'
import { insertIndexFromRowRects, moveListItem } from '@/modules/system/composables/listReorder'
import { useListReorderDrag } from '@/modules/system/composables/useListReorderDrag'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  DocumentCopy,
  Plus,
  Delete,
  Operation
} from '@element-plus/icons-vue'
import type { ButtonFormFieldConfig } from '@/modules/system/api/menu'
import type { ColumnConfig } from '@/modules/system/api/menu'
import { isTreeSelectControl } from '@/modules/system/composables/treeOptions'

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
  sql: '',
  treeCheckStrictly: false,
  treeDefaultExpandAll: false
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
    showFailure(error, sysText('加载数据字典失败'))
  }

  // 解析已有的数据源配置
  const dataSource = field.dataSource || ''
  dataSourceForm.treeCheckStrictly = Boolean(field.treeCheckStrictly)
  dataSourceForm.treeDefaultExpandAll = Boolean(field.treeDefaultExpandAll)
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
    // 默认状态（树形下拉默认切到 SQL）
    dataSourceForm.type = isTreeSelectControl(field.controlTypeCode) ? 'sql' : 'dict'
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
  currentEditingField.value.treeCheckStrictly =
    isTreeSelectControl(currentEditingField.value.controlTypeCode) && dataSourceForm.treeCheckStrictly
      ? true
      : undefined
  currentEditingField.value.treeDefaultExpandAll =
    isTreeSelectControl(currentEditingField.value.controlTypeCode) && dataSourceForm.treeDefaultExpandAll
      ? true
      : undefined

  dataSourceDialogVisible.value = false
  ElMessage.success(sysText('数据源配置已保存'))
}

/**
 * Clear data source
 */
function clearDataSource() {
  if (currentEditingField.value) {
    currentEditingField.value.dataSource = ''
    currentEditingField.value.treeCheckStrictly = undefined
    currentEditingField.value.treeDefaultExpandAll = undefined
  }
  dataSourceForm.type = 'dict'
  dataSourceForm.dictTypeId = null
  dataSourceForm.sql = ''
  dataSourceForm.treeCheckStrictly = false
  dataSourceForm.treeDefaultExpandAll = false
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
  ElMessage.success(sysText('验证规则已保存'))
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

  ElMessage.success(sysText('已清空验证规则'))
}

/**
 * Copy from column configuration
 */
function copyFromColumnConfig() {
  if (!props.columnList || props.columnList.length === 0) {
    ElMessage.warning(sysText('没有可用的列配置'))
    return
  }

  // Filter based on button type
  const filteredColumns = props.columnList.filter(col => {
    const hasField = col.field && col.field.trim() !== ''

    // 所有按钮类型: 包含所有字段(不管是否隐藏)
    return hasField
  })

  if (filteredColumns.length === 0) {
    ElMessage.warning(sysText('没有找到符合条件的列配置'))
    return
  }

  // Convert to ButtonFormFieldConfig
  fields.value = filteredColumns.map(col => {
    return {
      field: col.field,
      remark: col.remark,
      columnName: col.columnName || col.field?.toUpperCase(),
      controlTypeCode: col.controlTypeCode || 'ControlType_String',
      dataSource: col.dataSource,
      treeCheckStrictly: col.treeCheckStrictly,
      treeDefaultExpandAll: col.treeDefaultExpandAll,
      validationRules: col.rules,
      // 映射: 列配置属性 → 按钮formFields属性
      isHidden: col.isHidden || false   // 列配置隐藏 → 表单字段隐藏
    }
  })

  ElMessage.success(sysText('已复制 {0} 个字段配置', fields.value.length))
}

/**
 * Add new field
 */
function addField() {
  fields.value.push({
    field: '',
    columnName: '',
    controlTypeCode: 'ControlType_String',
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
    sysText('确定要清空所有字段配置吗？此操作不可恢复。'),
    sysText('清空字段'),
    {
      confirmButtonText: sysText('确定'),
      cancelButtonText: sysText('取消'),
      type: 'warning'
    }
  ).then(() => {
    fields.value = []
    ElMessage.success(sysText('已清空所有字段'))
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

const tableWrap = ref<HTMLElement>()
const tableRef = ref<{ $el?: HTMLElement }>()
const layoutTick = ref(0)
let bodyScroller: HTMLElement | null = null

function mainBodyWrapper(): HTMLElement | null {
  const root = tableRef.value?.$el || tableWrap.value
  return (root?.querySelector('.el-table__inner-wrapper > .el-table__body-wrapper') as HTMLElement | null)
    || (root?.querySelector('.el-table__body-wrapper') as HTMLElement | null)
    || null
}

function formRows(): HTMLElement[] {
  const body = mainBodyWrapper()
  return body ? Array.from(body.querySelectorAll('.el-table__row')) : []
}

function getFormScroller() {
  const body = mainBodyWrapper()
  return (body?.querySelector('.el-scrollbar__wrap') as HTMLElement | null) || body || tableWrap.value
}

function bumpLayout() {
  layoutTick.value++
}

function bindBodyScroll() {
  const next = getFormScroller() || null
  if (bodyScroller === next) return
  bodyScroller?.removeEventListener('scroll', bumpLayout)
  bodyScroller = next
  bodyScroller?.addEventListener('scroll', bumpLayout)
}

const { draggingFrom, insertBefore, start } = useListReorderDrag({
  getScroller: getFormScroller,
  getDropRoot: () => tableWrap.value,
  getInsertIndex: clientY => insertIndexFromRowRects(
    clientY,
    formRows().map(row => {
      const rect = row.getBoundingClientRect()
      return { top: rect.top, height: rect.height }
    })
  ),
  commit: (from, insertAt) => {
    moveListItem(fields.value, from, insertAt)
  },
  onChange: bumpLayout
})

function formRowClassName({ rowIndex }: { rowIndex: number }) {
  return draggingFrom.value === rowIndex ? 'is-reorder-dragging' : ''
}

const insertLineStyle = computed(() => {
  layoutTick.value
  const wrap = tableWrap.value
  if (!wrap || insertBefore.value == null) return { display: 'none' }
  const wrapRect = wrap.getBoundingClientRect()
  const rows = formRows()
  let top = 0
  if (!rows.length) {
    top = 0
  } else if (insertBefore.value >= rows.length) {
    top = rows[rows.length - 1].getBoundingClientRect().bottom - wrapRect.top
  } else {
    top = rows[insertBefore.value].getBoundingClientRect().top - wrapRect.top
  }
  return { top: `${top}px` }
})

onMounted(() => {
  nextTick(bindBodyScroll)
})

watch(() => fields.value.length, () => {
  nextTick(bindBodyScroll)
})

onBeforeUnmount(() => {
  bodyScroller?.removeEventListener('scroll', bumpLayout)
})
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

  .column-table-wrap {
    position: relative;
  }

  .column-table {
    width: 100%;
  }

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

  .drag-handle:active {
    cursor: grabbing;
  }

  .form-field-insert {
    position: absolute;
    left: 8px;
    right: 8px;
    z-index: 4;
    height: 2px;
    margin-top: -1px;
    background: var(--el-color-primary);
    pointer-events: none;
  }

  :deep(.el-table__row.is-reorder-dragging) {
    opacity: 0.45;
  }

  .remove-field {
    width: 36px;
    height: 36px;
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
