<template>
  <div class="button-page-content" :class="{ 'is-fullscreen': props.isFullscreen }">
    <!-- 查询区域 -->
    <el-card v-if="hasSearchableColumns" shadow="never" class="search-card">
      <div class="search-form-wrapper">
        <el-form :inline="true" :model="searchForm" class="search-form">
          <!-- 普通查询条件（自动换行） -->
          <template v-for="col in normalSearchColumns" :key="col.field">
            <el-form-item
              :label="getColumnLabelForForm(col)"
              :class="col.controlTypeCode === 'ControlType_Date' || col.controlTypeCode === 'ControlType_DateTime' ? 'date-range-item' : ''"
            >
              <!-- 日期范围选择器 -->
              <el-date-picker
                v-if="col.controlTypeCode === 'ControlType_Date'"
                v-model="searchForm[col.field]"
                type="daterange"
                start-placeholder="开始日期"
                end-placeholder="结束日期"
                clearable
                value-format="YYYY-MM-DD"
                style="width: 220px"
              />
              <!-- 日期时间范围选择器 -->
              <el-date-picker
                v-else-if="col.controlTypeCode === 'ControlType_DateTime'"
                v-model="searchForm[col.field]"
                type="datetimerange"
                start-placeholder="开始时间"
                end-placeholder="结束时间"
                clearable
                value-format="YYYY-MM-DD HH:mm:ss"
                style="width: 360px"
              />
              <!-- 下拉框（仅当配置了数据源时才显示选项） -->
              <el-select
                v-else-if="(col.controlTypeCode === 'ControlType_Select') && col.dataSource"
                v-model="searchForm[col.field]"
                :placeholder="`请选择${getColumnLabelForForm(col)}`"
                clearable
                style="width: 190px"
              >
                <el-option
                  v-for="item in getDictionaryData(col.field)"
                  :key="item.id || item.value"
                  :label="item.text || item.label"
                  :value="item.id || item.value"
                />
              </el-select>
              <!-- 多选下拉框 -->
              <el-select
                v-else-if="col.controlTypeCode === 'ControlType_MultiSelect' && col.dataSource"
                v-model="searchForm[col.field]"
                :placeholder="`请选择${getColumnLabelForForm(col)}`"
                clearable
                multiple
                collapse-tags
                collapse-tags-tooltip
                style="width: 190px"
              >
                <el-option
                  v-for="item in getDictionaryData(col.field)"
                  :key="item.id || item.value"
                  :label="item.text || item.label"
                  :value="item.id || item.value"
                />
              </el-select>
              <!-- 数字输入框 -->
              <el-input-number
                v-else-if="col.controlTypeCode === 'ControlType_Number'"
                v-model="searchForm[col.field]"
                :placeholder="`请输入${getColumnLabelForForm(col)}`"
                clearable
              />
              <!-- 文本框（兜底） -->
              <el-input
                v-else
                v-model="searchForm[col.field]"
                :placeholder="`请输入${getColumnLabelForForm(col)}`"
                clearable
              />
            </el-form-item>
          </template>
        </el-form>

        <!-- 右侧按钮组 -->
        <div class="search-actions">
          <el-button @click="handleReset">
            刷新
          </el-button>
          <el-button type="primary" @click="handleSearch">
            查询
          </el-button>
        </div>
      </div>
    </el-card>

      <!-- 工具栏按钮 -->
    <div v-if="toolbarButtons.length > 0" class="toolbar-actions">
      <el-button
        v-for="btn in toolbarButtons"
        :key="btn.buttonCode"
        :icon="btn.icon"
        :type="getButtonType(btn.typeCode)"
        @click="handleButtonClick(btn)"
      >
        {{ getButtonLabel(btn) }}
      </el-button>
    </div>

    <el-table
      :data="tableData"
      :border="true"
      :stripe="true"
      v-loading="loading"
      @selection-change="handleSelectionChange"
      @sort-change="handleSortChange"
    >
      <!-- 复选框列 -->
      <el-table-column
        v-if="pageConfig.enableCheckbox === 1"
        type="selection"
        width="55"
      />

      <!-- 动态列（过滤隐藏列） -->
      <el-table-column
        v-for="col in visibleColumns"
        :key="col.field"
        :prop="col.field"
        :label="getColumnLabel(col)"
        :width="col.width || undefined"
        :sortable="col.isSortable ? 'custom' : false"
        align="center"
        :show-overflow-tooltip="true"
      >
        <template #default="{ row }">
          <span>{{ formatCellValue(row, col) }}</span>
        </template>
      </el-table-column>

      <!-- 操作列 -->
      <el-table-column
        v-if="rowButtons.length > 0"
        label="操作"
        :width="rowButtons.length * 80"
        fixed="right"
      >
        <template #default="{ row }">
          <el-button
            v-for="btn in rowButtons"
            :key="btn.buttonCode"
            :icon="btn.icon"
            size="small"
            link
            @click="handleRowButtonClick(btn, row)"
          >
            {{ getButtonLabel(btn) }}
          </el-button>
        </template>
      </el-table-column>
    </el-table>

    <!-- 分页 -->
    <div v-if="pageConfig.enablePagination === 1" class="pagination-container">
      <el-pagination
        v-model:current-page="currentPage"
        v-model:page-size="pageSize"
        :page-sizes="[10, 20, 50, 100]"
        :total="total"
        layout="total, sizes, prev, pager, next, jumper"
        @size-change="handleSizeChange"
        @current-change="handleCurrentChange"
      />
    </div>

    <!-- 编辑对话框 -->
    <el-dialog
      v-model="showEditDialog"
      :title="dialogTitle"
      :close-on-click-modal="false"
      :width="isFullscreen ? '100%' : '600px'"
      :fullscreen="isFullscreen"
      destroy-on-close
    >
      <el-form
        ref="editFormRef"
        :model="editForm"
        :rules="editFormRules"
        label-width="100px"
      >
        <template v-for="col in columns" :key="col.field">
          <!-- 过滤隐藏字段和表单隐藏字段，只显示配置为新增/编辑的字段 -->
          <el-form-item
            v-if="!col.isHidden && !col.hiddenInForm && ((dialogMode === 'add' && col.showInAdd) || (dialogMode !== 'add' && col.showInEdit))"
            :label="getColumnLabelForForm(col)"
            :prop="col.field"
          >
            <!-- 日期选择器 -->
            <el-date-picker
              v-if="col.controlTypeCode === 'ControlType_Date'"
              v-model="editForm[col.field]"
              type="date"
              :placeholder="`请选择${getColumnLabelForForm(col)}`"
              clearable
              value-format="YYYY-MM-DD"
              style="width: 100%"
              :disabled="col.isReadonly || dialogMode === 'view'"
            />
            <!-- 日期时间选择器 -->
            <el-date-picker
              v-else-if="col.controlTypeCode === 'ControlType_DateTime'"
              v-model="editForm[col.field]"
              type="datetime"
              :placeholder="`请选择${getColumnLabelForForm(col)}`"
              clearable
              value-format="YYYY-MM-DD HH:mm:ss"
              style="width: 100%"
              :disabled="col.isReadonly || dialogMode === 'view'"
            />
            <!-- 下拉框 -->
            <el-select
              v-else-if="col.controlTypeCode === 'ControlType_Select' && col.dataSource"
              v-model="editForm[col.field]"
              :placeholder="`请选择${getColumnLabelForForm(col)}`"
              clearable
              style="width: 100%"
              :disabled="col.isReadonly || dialogMode === 'view'"
            >
              <el-option
                v-for="item in getDictionaryData(col.field)"
                :key="item.id || item.value"
                :label="item.text || item.label"
                :value="item.id || item.value"
              />
            </el-select>
            <!-- 多选下拉框 -->
            <el-select
              v-else-if="col.controlTypeCode === 'ControlType_MultiSelect' && col.dataSource"
              v-model="editForm[col.field]"
              :placeholder="`请选择${getColumnLabelForForm(col)}`"
              clearable
              multiple
              style="width: 100%"
              :disabled="col.isReadonly || dialogMode === 'view'"
            >
              <el-option
                v-for="item in getDictionaryData(col.field)"
                :key="item.id || item.value"
                :label="item.text || item.label"
                :value="item.id || item.value"
              />
            </el-select>
            <!-- 数字输入框 -->
            <el-input-number
              v-else-if="col.controlTypeCode === 'ControlType_Number'"
              v-model="editForm[col.field]"
              :placeholder="`请输入${getColumnLabelForForm(col)}`"
              :disabled="col.isReadonly || dialogMode === 'view'"
              style="width: 100%"
            />
            <!-- 布尔值 -->
            <el-switch
              v-else-if="col.controlTypeCode === 'ControlType_Boolean' || col.controlTypeCode === 'CheckBox'"
              v-model="editForm[col.field]"
              :active-value="1"
              :inactive-value="0"
              :disabled="col.isReadonly || dialogMode === 'view'"
            />
            <!-- 密码框 -->
            <el-input
              v-else-if="col.controlTypeCode === 'PasswordBox'"
              v-model="editForm[col.field]"
              type="password"
              show-password
              :placeholder="`请输入${getColumnLabelForForm(col)}`"
              :disabled="col.isReadonly || dialogMode === 'view'"
            />
            <!-- 文本域 -->
            <el-input
              v-else-if="col.controlTypeCode === 'TextArea' || col.controlTypeCode === 'ControlType_MultiLineText'"
              v-model="editForm[col.field]"
              type="textarea"
              :rows="3"
              :placeholder="`请输入${getColumnLabelForForm(col)}`"
              :disabled="col.isReadonly || dialogMode === 'view'"
            />
            <!-- 默认文本框 -->
            <el-input
              v-else
              v-model="editForm[col.field]"
              :placeholder="`请输入${getColumnLabelForForm(col)}`"
              :disabled="col.isPrimaryKey || col.isReadonly || dialogMode === 'view'"
            />
          </el-form-item>
        </template>
      </el-form>
      <template #footer>
        <el-button @click="handleCancelEditDialog">取消</el-button>
        <el-button v-if="dialogMode !== 'view'" type="primary" @click="handleSaveEdit">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { menuApi } from '@/modules/system/api/menu'
import type { ButtonPageConfig, ButtonConfig } from '@/modules/system/api/menu'
import { useLocaleStore } from '@/store/modules/locale'
import request from '@/utils/request'

interface Props {
  pageConfig: ButtonPageConfig
  parentData: any
  /** 多语言配置 */
  i18nConfig?: Record<string, any>
  /** 按钮代码（用于查找对应的翻译） */
  buttonCode?: string
  /** 是否全屏 */
  isFullscreen?: boolean
  /** 菜单ID（用于API请求获取页面数据） */
  menuId?: string
}

const props = defineProps<Props>()
const emit = defineEmits(['close'])
const route = useRoute()

// 引入 locale store
const localeStore = useLocaleStore()
const { getI18nText } = localeStore

// 响应式数据
const loading = ref(false)
const tableData = ref<any[]>([])
const currentPage = ref(1)
const pageSize = ref(props.pageConfig.defaultPageSize || 20)
const total = ref(0)
const selectedRows = ref<any[]>([])

// 查询表单
const searchForm = ref<Record<string, any>>({})

// 编辑对话框相关状态
const showEditDialog = ref(false)
const dialogMode = ref<'add' | 'edit' | 'view'>('add')
const dialogTitle = ref('')
const editForm = ref<Record<string, any>>({})
const editFormRef = ref()
const editFormRules = ref<Record<string, any>>({})

// 文件上传列表缓存
const uploadFileLists = ref<Record<string, any[]>>({})

// 列配置
const columns = computed(() => {
  return props.pageConfig.columnList || []
})

// 可见列（过滤隐藏列）
const visibleColumns = computed(() => {
  return columns.value.filter((col: any) => !col.isHidden)
})

// 按钮配置
const allButtons = computed(() => {
  return props.pageConfig.buttonList || []
})

const toolbarButtons = computed(() => {
  return allButtons.value.filter(btn => btn.menuPositionCode === 'MenuPosition_ButtonBar')
})

const rowButtons = computed(() => {
  return allButtons.value.filter(btn =>
    btn.menuPositionCode === 'MenuPosition_Row' ||
    btn.menuPositionCode === 'MenuPosition_ContextMenu'
  )
})

// 是否有可查询列
const hasSearchableColumns = computed(() => {
  return normalSearchColumns.value.length > 0
})

// 普通查询列（非高级查询）
const normalSearchColumns = computed(() => {
  return columns.value.filter((col: any) => col.isSearchable && !col.isAdvancedSearch)
})

// 获取列标签（支持多语言）
const getColumnLabel = (col: any) => {
  // 如果有 i18n 配置，尝试获取翻译
  if (props.i18nConfig && props.buttonCode) {
    const buttonI18n = props.i18nConfig.buttons?.[props.buttonCode]
    const columnI18n = buttonI18n?.dialogConfig?.columns?.[col.field]
    const translatedLabel = getI18nText(columnI18n?.label)
    if (translatedLabel) return translatedLabel
  }
  // 回退到原始列名
  return col.columnName || col.field
}

// 获取按钮标签（支持多语言）
const getButtonLabel = (btn: ButtonConfig) => {
  // 如果有 i18n 配置，尝试获取翻译
  if (props.i18nConfig && props.buttonCode) {
    const buttonI18n = props.i18nConfig.buttons?.[props.buttonCode]
    const btnI18n = buttonI18n?.dialogConfig?.buttons?.[btn.buttonCode]
    const translatedLabel = getI18nText(btnI18n?.label)
    if (translatedLabel) return translatedLabel
  }
  // 回退到原始按钮名
  return btn.buttonName || ''
}

// 获取列标签（用于表单，支持多语言）
const getColumnLabelForForm = (col: any) => {
  const label = getColumnLabel(col)
  // 如果标签为空，返回字段名作为备选
  if (!label || label.trim() === '') {
    return col.field || '未命名'
  }
  return label
}

// 获取字典数据
const getDictionaryData = (field: string) => {
  // 从数据源缓存中获取
  const column = columns.value.find((col: any) => col.field === field)
  if (column?.dataSource) {
    const dataSourceKey = `${field}_${column.dataSource}`
    return dataSourceCache.value[dataSourceKey] || []
  }
  return []
}

// 查询
const handleSearch = () => {
  currentPage.value = 1
  loadData()
}

// 重置查询
const handleReset = () => {
  searchForm.value = {}
  currentPage.value = 1
  loadData()
}

// 获取当前页面的 menuId
const getCurrentMenuId = (): string => {
  // 优先使用 prop 传递的 menuId
  if (props.menuId) {
    return props.menuId
  }

  // 回退到路由参数获取
  const paramsMenuId = route.params.menuId
  if (paramsMenuId) {
    return Array.isArray(paramsMenuId) ? paramsMenuId[0] : paramsMenuId
  }

  const queryMenuId = route.query.menuId
  if (queryMenuId) {
    if (Array.isArray(queryMenuId)) {
      return queryMenuId[0] || ''
    }
    return queryMenuId || ''
  }

  return ''
}

// 构建查询参数
const buildQueryParams = () => {
  const params: Record<string, any> = {}

  // 数据映射（支持多字段映射）
  if (props.pageConfig.dataMapping) {
    let mappings: any[] = []
    try {
      // 尝试解析 JSON 字符串
      mappings = typeof props.pageConfig.dataMapping === 'string'
        ? JSON.parse(props.pageConfig.dataMapping)
        : props.pageConfig.dataMapping
    } catch {
      mappings = []
    }

    if (Array.isArray(mappings) && mappings.length > 0) {
      mappings.forEach((mapping: any) => {
        if (mapping.sourceField && mapping.targetField) {
          // 尝试直接匹配（区分大小写）
          let sourceValue = props.parentData?.[mapping.sourceField]

          // 如果没找到，尝试不区分大小写匹配
          if (sourceValue === undefined && props.parentData) {
            const keyLower = mapping.sourceField.toLowerCase()
            const matchedKey = Object.keys(props.parentData).find(
              k => k.toLowerCase() === keyLower
            )
            if (matchedKey) {
              sourceValue = props.parentData[matchedKey]
            }
          }

          if (sourceValue !== undefined && sourceValue !== null) {
            params[mapping.targetField] = sourceValue
          }
        }
      })
    }
  }

  // 添加查询表单的参数（排除空值）
  Object.entries(searchForm.value).forEach(([key, value]) => {
    if (value !== undefined && value !== null && value !== '') {
      params[key] = value
    }
  })

  return params
}

// SQL占位符替换
const replaceSqlPlaceholders = (sql: string, params: Record<string, any>) => {
  let result = sql
  Object.entries(params).forEach(([key, value]) => {
    // 替换 #{key} 格式的占位符，值需要加单引号（字符串类型）
    const regex1 = new RegExp(`#\\{${key}\\}`, 'g')
    result = result.replace(regex1, `'${String(value).replace(/'/g, "''")}'`)
    // 替换 {{key}} 和 {key} 格式的占位符，值也需要加单引号
    const regex2 = new RegExp(`\\{\\{?${key}\\}?\\}`, 'g')
    result = result.replace(regex2, `'${String(value).replace(/'/g, "''")}'`)
  })
  return result
}

// 构建带WHERE条件的SQL
const buildSqlWithWhere = (baseSql: string, params: Record<string, any>) => {
  if (!baseSql || Object.keys(params).length === 0) {
    return baseSql
  }

  const trimmedSql = baseSql.trim()

  // 检查SQL是否已包含WHERE子句
  const hasWhere = /\bWHERE\b/i.test(trimmedSql)

  if (!hasWhere) {
    // 没有WHERE，添加WHERE子句（使用 #{key} 格式的占位符）
    const conditions = Object.keys(params).map(key => `${key} = #{${key}}`)
    const whereClause = conditions.join(' AND ')
    return `${trimmedSql} WHERE ${whereClause}`
  }

  return trimmedSql
}

// 加载数据
const loadData = async () => {
  loading.value = true
  try {
    const params = buildQueryParams()

    let sql = props.pageConfig.sqlText || ''

    // 如果有数据映射参数，自动添加WHERE条件
    if (sql && Object.keys(params).length > 0) {
      sql = buildSqlWithWhere(sql, params)
      // 然后替换占位符为实际值
      sql = replaceSqlPlaceholders(sql, params)
    }

    const response = await menuApi.queryDynamicData({
      menuId: getCurrentMenuId(), // 使用当前页面的menuId
      sql: sql,
      pageNum: currentPage.value,
      pageSize: pageSize.value,
      params: params, // 使用数据映射构建的参数
      sortField: props.pageConfig.sortField,
      sortOrder: (props.pageConfig.sortOrder || 'asc').toUpperCase() as any,
      locale: localeStore.locale, // 传递当前语言
      i18nConfig: props.i18nConfig && props.buttonCode ? JSON.stringify({
        buttons: {
          [props.buttonCode]: props.i18nConfig.buttons?.[props.buttonCode]
        }
      }) : undefined // 传递弹窗按钮的 i18n 配置（转换为 JSON 字符串）
    })

    const responseData = (response as any).data || response
    tableData.value = responseData.records || []
    total.value = responseData.total || 0
  } catch (error: any) {
    console.error('[ButtonPageContent] 加载数据失败:', error)
    ElMessage.error(error.message || error.errorMsg || '加载数据失败')
  } finally {
    loading.value = false
  }
}

// 数据源缓存（避免重复查询）
const dataSourceCache = ref<Record<string, any[]>>({})
const dataSourceLoading = ref<Record<string, boolean>>({})

// 预加载所有列的数据源
const preloadDataSources = async () => {
  const columns = props.pageConfig.columnList || []
  const promises: Promise<void>[] = []

  columns.forEach((col: any) => {
    if (col.dataSource) {
      promises.push(loadDataSourceForColumn(col))
    }
  })

  await Promise.allSettled(promises)
}

// 为单个列加载数据源
const loadDataSourceForColumn = async (col: any) => {
  const dataSourceKey = `${col.field}_${col.dataSource}`

  // 如果已经在加载中，跳过
  if (dataSourceLoading.value[dataSourceKey]) return

  // 如果已经加载过，跳过
  if (dataSourceCache.value[dataSourceKey]) return

  dataSourceLoading.value[dataSourceKey] = true

  try {
    const data = await loadDataSource(col.dataSource)
    if (data) {
      dataSourceCache.value[dataSourceKey] = data
    }
  } catch (error) {
    console.error(`[ButtonPageContent] 加载列 ${col.field} 的数据源失败:`, error)
  } finally {
    dataSourceLoading.value[dataSourceKey] = false
  }
}

// 加载数据源
const loadDataSource = async (dataSourceConfig: string): Promise<any[] | null> => {
  if (!dataSourceConfig) return null

  try {
    // SQL 数据源
    if (dataSourceConfig.startsWith('SQL:')) {
      const sql = dataSourceConfig.substring(4).trim()
      const response = await menuApi.queryDataSource(sql)
      return (response as any).data || response || []
    }

    // 字典数据源
    if (dataSourceConfig.startsWith('DIC:')) {
      const dictCode = dataSourceConfig.substring(4).trim()
      // TODO: 从字典服务加载
      return null
    }

    // JSON 数组数据源
    if (dataSourceConfig.startsWith('[') || dataSourceConfig.startsWith('{')) {
      return JSON.parse(dataSourceConfig)
    }

    return null
  } catch (error) {
    console.error('[ButtonPageContent] 解析数据源配置失败:', error)
    return null
  }
}

// 格式化单元格值
const formatCellValue = (row: any, col: any) => {
  const value = row[col.field]
  if (value === null || value === undefined) return ''

  // 处理布尔类型
  if (col.controlTypeCode === 'ControlType_Boolean' || col.controlTypeCode === 'CheckBox') {
    return value === 1 || value === '1' || value === true ? '是' : '否'
  }

  // 处理下拉框等数据源
  if (col.dataSource) {
    const dataSourceKey = `${col.field}_${col.dataSource}`
    const dataSource = dataSourceCache.value[dataSourceKey]

    if (dataSource && Array.isArray(dataSource)) {
      const found = dataSource.find((item: any) =>
        String(item.value) === String(value) ||
        String(item.id) === String(value) ||
        String(item.code) === String(value)
      )
      return found ? (found.label || found.text || found.name || found.description) : value
    }
  }

  return value
}

// 获取按钮类型
const getButtonType = (typeCode: string) => {
  const typeMap: Record<string, any> = {
    'ButtonType_AddButton': 'primary',
    'ButtonType_EditButton': 'primary',
    'ButtonType_DeleteButton': 'danger',
    'ButtonType_ExportButton': 'success'
  }
  return typeMap[typeCode] || 'default'
}

// ==================== 按钮操作辅助函数 ====================

/**
 * 判断按钮是否配置了API
 */
const hasButtonApi = (btn: any): boolean => {
  return !!(btn.apiUrl && btn.apiUrl.trim())
}

/**
 * 判断按钮是否配置了SQL
 */
const hasButtonSql = (btn: any): boolean => {
  return !!(btn.sqlText && btn.sqlText.trim() || (btn.url && btn.url.trim() && !btn.url.includes('字段1')))
}

/**
 * 确保主键字段为字符串类型（避免JavaScript大整数精度丢失）
 */
const ensurePrimaryKeyAsString = (row: any) => {
  if (!props.pageConfig?.columnList) return row

  const result = { ...row }
  props.pageConfig.columnList.forEach((col: any) => {
    if (col.isPrimaryKey === true && row[col.field] != null) {
      result[col.field] = String(row[col.field])
    }
  })
  return result
}

/**
 * 转换行数据为编辑表单数据格式（处理布尔值转换和类型匹配）
 */
const convertRowDataForEdit = (row: any) => {
  const converted: any = {}

  if (!props.pageConfig?.columnList) return row

  props.pageConfig.columnList.forEach((col: any) => {
    const value = row[col.field]

    // 主键字段：确保作为字符串处理
    if (col.isPrimaryKey === true) {
      converted[col.field] = value != null ? String(value) : value
      return
    }

    // 密码框类型：在编辑模式下清空密码值
    if (col.controlTypeCode === 'PasswordBox') {
      converted[col.field] = ''
      return
    }

    // 布尔值类型：将 true/false 转换为 1/0
    if (col.controlTypeCode === 'ControlType_Boolean' || col.controlTypeCode === 'CheckBox') {
      if (value === true || value === 'true') {
        converted[col.field] = 1
      } else if (value === false || value === 'false') {
        converted[col.field] = 0
      } else {
        converted[col.field] = value
      }
    }
    // 下拉框类型：将值转换为字符串
    else if ((col.controlTypeCode === 'ControlType_Select' || col.controlTypeCode === 'DropDownList') && col.dataSource) {
      converted[col.field] = value != null ? String(value) : value
    }
    // 多选下拉框类型：将逗号分隔的字符串转换为数组
    else if (col.controlTypeCode === 'ControlType_MultiSelect' && col.dataSource) {
      if (value && typeof value === 'string' && value.trim() !== '') {
        converted[col.field] = value.split(',').map((v: string) => v.trim()).filter((v: string) => v !== '')
      } else {
        converted[col.field] = []
      }
    }
    else {
      converted[col.field] = value
    }
  })

  // 复制其他字段
  Object.keys(row).forEach(key => {
    if (!(key in converted)) {
      converted[key] = row[key]
    }
  })

  return converted
}

/**
 * 替换API参数中的模板变量
 * 支持格式: #{field} 单行字段值, #{fields} 多行字段值数组
 */
const replaceApiTemplateParams = (templateParams: string, data: any): any => {
  if (!templateParams || !templateParams.trim()) {
    return {}
  }

  try {
    let templateStr = templateParams
    const isArray = Array.isArray(data) && data.length > 0
    const rowData = isArray ? data[0] : data

    if (rowData && typeof rowData === 'object') {
      // 先处理多选占位符 #{fields}
      templateStr = templateStr.replace(/\#\{(\w+)s\}/g, (match, field) => {
        let values: any[]
        if (isArray) {
          values = data.map((item: any) => item[field]).filter((v: any) => v !== undefined && v !== null)
        } else {
          const value = rowData[field]
          values = (value !== undefined && value !== null) ? [value] : []
        }
        if (values.length > 0) {
          return JSON.stringify(values)
        }
        return match
      })

      // 再处理单选占位符 #{field}
      templateStr = templateStr.replace(/\#\{(\w+)\}/g, (match, field) => {
        const value = rowData[field]
        if (value !== undefined && value !== null) {
          return String(value)
        }
        return match
      })
    }

    return JSON.parse(templateStr)
  } catch (error) {
    console.error('[ButtonPageContent] replaceApiTemplateParams error:', error)
    return {}
  }
}

/**
 * 执行按钮API调用
 */
const executeButtonApi = async (btn: any, data: any | any[] | null) => {
  if (!btn.apiUrl) {
    throw new Error('未配置API地址')
  }

  let requestParams: any = {}

  if (btn.apiParams && btn.apiParams.trim()) {
    requestParams = replaceApiTemplateParams(btn.apiParams, data)
  } else if (data) {
    if (Array.isArray(data)) {
      requestParams = { items: data }
    } else {
      requestParams = data
    }
  }

  const method = (btn.apiMethod || 'POST').toUpperCase()
  let response: any

  switch (method) {
    case 'GET':
      response = await request.get(btn.apiUrl, { params: requestParams })
      break
    case 'POST':
      response = await request.post(btn.apiUrl, requestParams)
      break
    case 'PUT':
      response = await request.put(btn.apiUrl, requestParams)
      break
    case 'DELETE':
      if (Object.keys(requestParams).length > 0) {
        response = await request.delete(btn.apiUrl, { data: requestParams })
      } else {
        response = await request.delete(btn.apiUrl)
      }
      break
    default:
      throw new Error(`不支持的请求方式: ${method}`)
  }

  return response
}

/**
 * 执行按钮操作 (优先API,其次SQL)
 */
const executeButtonAction = async (btn: any, data: any | any[] | null, menuId?: string, action?: string) => {
  if (hasButtonApi(btn)) {
    return await executeButtonApi(btn, data)
  } else if (hasButtonSql(btn)) {
    const sql = btn.sqlText || btn.url
    let sqlAction = action || 'custom'
    if (sqlAction === 'custom') {
      if (btn.typeCode === 'ButtonType_AddButton') {
        sqlAction = 'add'
      } else if (btn.typeCode === 'ButtonType_EditButton') {
        sqlAction = 'edit'
      } else if (btn.typeCode === 'ButtonType_DeleteButton') {
        sqlAction = 'delete'
      }
    }

    return await menuApi.queryDynamicData({
      menuId: menuId || getCurrentMenuId(),
      pageNum: 1,
      pageSize: 1,
      params: {
        ...(data || {}),
        _action: sqlAction,
        _sql: sql
      }
    })
  } else {
    throw new Error('按钮未配置SQL或API')
  }
}

/**
 * 重置上传文件列表
 */
const resetUploadFileLists = () => {
  uploadFileLists.value = {}
}

/**
 * 从URL提取文件名
 */
const getFileNameFromUrl = (url: string) => {
  if (!url) return ''
  const parts = url.split('/')
  return parts[parts.length - 1]
}

// 选择变化
const handleSelectionChange = (selection: any[]) => {
  selectedRows.value = selection
}

// 排序变化
const handleSortChange = (sortData: { column: any; prop: string; order: string | null }) => {
  // 更新排序参数并重新加载数据
  if (sortData.prop) {
    props.pageConfig.sortField = sortData.prop
    props.pageConfig.sortOrder = sortData.order === 'descending' ? 'desc' : 'asc'
    loadData()
  }
}

// 分页变化
const handleSizeChange = (size: number) => {
  pageSize.value = size
  loadData()
}

const handleCurrentChange = (page: number) => {
  currentPage.value = page
  loadData()
}

// 工具栏按钮点击
const handleButtonClick = async (btn: ButtonConfig) => {
  switch (btn.typeCode) {
    case 'ButtonType_AddButton':
      dialogMode.value = 'add'
      dialogTitle.value = `新增 - ${getButtonLabel(btn)}`
      // 清空表单
      Object.keys(editForm.value).forEach(key => delete editForm.value[key])
      resetUploadFileLists()
      // 初始化所有字段的默认值
      if (props.pageConfig?.columnList) {
        props.pageConfig.columnList.forEach((col: any) => {
          if (col.showInAdd === true) {
            if (col.controlTypeCode === 'ControlType_Boolean' || col.controlTypeCode === 'CheckBox') {
              editForm.value[col.field] = 0
            } else if (col.controlTypeCode === 'ControlType_MultiSelect') {
              editForm.value[col.field] = []
            } else {
              editForm.value[col.field] = ''
            }
          }
        })
      }
      showEditDialog.value = true
      break

    case 'ButtonType_EditButton':
      if (selectedRows.value.length === 0) {
        ElMessage.warning('请先选择一行数据')
        return
      }
      if (selectedRows.value.length > 1) {
        ElMessage.warning('编辑操作只能选择一行数据')
        return
      }
      dialogMode.value = 'edit'
      dialogTitle.value = `编辑 - ${getButtonLabel(btn)}`
      Object.keys(editForm.value).forEach(key => delete editForm.value[key])
      resetUploadFileLists()
      Object.assign(editForm.value, convertRowDataForEdit(selectedRows.value[0]))
      showEditDialog.value = true
      break

    case 'ButtonType_DeleteButton':
      if (selectedRows.value.length === 0) {
        ElMessage.warning('请先选择要删除的数据')
        return
      }
      try {
        await ElMessageBox.confirm(`确定要删除选中的 ${selectedRows.value.length} 条数据吗？`, '操作确认', {
          confirmButtonText: '确定',
          cancelButtonText: '取消',
          type: 'warning'
        })

        const menuId = getCurrentMenuId()
        if (!hasButtonApi(btn) && !hasButtonSql(btn)) {
          ElMessage.error('未配置删除API或SQL')
          return
        }

        for (const row of selectedRows.value) {
          await executeButtonAction(btn, ensurePrimaryKeyAsString(row), menuId)
        }

        ElMessage.success('删除成功')
        loadData()
      } catch (error: any) {
        if (error !== 'cancel' && error !== 'close') {
          ElMessage.error(error.message || '操作失败')
        }
      }
      break

    case 'ButtonType_OperationButton':
      try {
        const menuId = getCurrentMenuId()
        if (!hasButtonApi(btn) && !hasButtonSql(btn)) {
          ElMessage.error('未配置操作API或SQL')
          return
        }

        let dataToPass: any = null
        if (selectedRows.value.length > 0) {
          dataToPass = selectedRows.value
        } else {
          ElMessage.warning('请先选择一行数据')
          return
        }

        const result = await executeButtonAction(btn, dataToPass, menuId)

        if (result && typeof result === 'object' && result.message) {
          ElMessage.success(result.message)
        } else {
          ElMessage.success('操作成功')
        }

        loadData()
      } catch (error: any) {
        ElMessage.error(error.message || '操作失败')
      }
      break

    default:
      ElMessage.info(`点击按钮: ${btn.buttonName}`)
      break
  }
}

// 行按钮点击
const handleRowButtonClick = async (btn: ButtonConfig, row: any) => {
  switch (btn.typeCode) {
    case 'ButtonType_EditButton':
      dialogMode.value = 'edit'
      dialogTitle.value = `编辑 - ${getButtonLabel(btn)}`
      Object.keys(editForm.value).forEach(key => delete editForm.value[key])
      resetUploadFileLists()
      Object.assign(editForm.value, convertRowDataForEdit(row))
      showEditDialog.value = true
      break

    case 'ButtonType_ViewButton':
      dialogMode.value = 'view'
      dialogTitle.value = `查看 - ${getButtonLabel(btn)}`
      Object.keys(editForm.value).forEach(key => delete editForm.value[key])
      resetUploadFileLists()
      Object.assign(editForm.value, convertRowDataForEdit(row))
      showEditDialog.value = true
      break

    case 'ButtonType_DeleteButton':
      try {
        await ElMessageBox.confirm('确定要删除这条数据吗？', '操作确认', {
          confirmButtonText: '确定',
          cancelButtonText: '取消',
          type: 'warning'
        })

        const menuId = getCurrentMenuId()
        if (!hasButtonApi(btn) && !hasButtonSql(btn)) {
          ElMessage.error('未配置删除API或SQL')
          return
        }

        await executeButtonAction(btn, ensurePrimaryKeyAsString(row), menuId)

        ElMessage.success('删除成功')
        loadData()
      } catch (error: any) {
        if (error !== 'cancel' && error !== 'close') {
          ElMessage.error(error.message || '操作失败')
        }
      }
      break

    case 'ButtonType_OperationButton':
      try {
        const menuId = getCurrentMenuId()
        if (!hasButtonApi(btn) && !hasButtonSql(btn)) {
          ElMessage.error('未配置操作API或SQL')
          return
        }

        const result = await executeButtonAction(btn, ensurePrimaryKeyAsString(row), menuId)

        if (result && typeof result === 'object' && result.message) {
          ElMessage.success(result.message)
        } else {
          ElMessage.success('操作成功')
        }

        loadData()
      } catch (error: any) {
        ElMessage.error(error.message || '操作失败')
      }
      break

    default:
      ElMessage.info(`点击按钮: ${btn.buttonName}`)
      break
  }
}

// 初始化
onMounted(async () => {
  // 预加载数据源
  await preloadDataSources()

  // 加载数据
  loadData()
})

// 取消编辑对话框
const handleCancelEditDialog = () => {
  showEditDialog.value = false
  Object.keys(editForm.value).forEach(key => delete editForm.value[key])
  resetUploadFileLists()
}

// 保存编辑
const handleSaveEdit = async () => {
  if (!editFormRef.value) return

  try {
    await editFormRef.value.validate()

    const menuId = getCurrentMenuId()

    let currentBtn: any = null
    if (dialogMode.value === 'add') {
      currentBtn = toolbarButtons.value.find((btn: any) => btn.typeCode === 'ButtonType_AddButton')
    } else if (dialogMode.value === 'edit') {
      currentBtn = rowButtons.value.find((btn: any) => btn.typeCode === 'ButtonType_EditButton')
    }

    if (!currentBtn) {
      ElMessage.error('未找到对应的按钮配置')
      return
    }

    if (!hasButtonApi(currentBtn) && !hasButtonSql(currentBtn)) {
      ElMessage.error('未配置保存API或SQL')
      return
    }

    // 转换 MultiSelect 数值为逗号分隔的字符串
    const submitData = { ...editForm.value }
    if (props.pageConfig?.columnList) {
      props.pageConfig.columnList.forEach((col: any) => {
        if (col.controlTypeCode === 'ControlType_MultiSelect' && col.dataSource) {
          if (Array.isArray(submitData[col.field])) {
            submitData[col.field] = submitData[col.field].join(',')
          }
        }
      })
    }

    await executeButtonAction(currentBtn, submitData, menuId)

    ElMessage.success('保存成功')
    showEditDialog.value = false
    Object.keys(editForm.value).forEach(key => delete editForm.value[key])
    resetUploadFileLists()
    loadData()
  } catch (error: any) {
    if (error !== 'cancel' && error !== 'close') {
      ElMessage.error(error.message || '操作失败')
    }
  }
}

// 暴露刷新方法
defineExpose({
  refresh: loadData
})
</script>

<style scoped>
.button-page-content {
  min-height: 200px;
}

.pagination-container {
  display: flex;
  justify-content: flex-end;
  margin-top: 16px;
}

.toolbar-actions {
  display: flex;
  gap: 8px;
  margin-bottom: 16px;
}

.search-card {
  margin-bottom: 16px;

  :deep(.el-card__body) {
    padding: 8px 12px;
  }

  .search-form-wrapper {
    display: flex;
    align-items: flex-start;
    gap: 8px;

    .search-form {
      flex: 1;
      min-width: 0;

      :deep(.el-form) {
        display: flex !important;
        flex-wrap: wrap !important;
        align-items: flex-start;
      }

      :deep(.el-form-item) {
        display: inline-flex !important;
        margin-bottom: 10px;
        margin-right: 10px;

        .el-form-item__content {
          width: 190px;
        }

        /* 日期范围选择器需要更宽的空间 */
        &.date-range-item .el-form-item__content {
          width: auto;
        }
      }
    }

    .search-actions {
      display: flex;
      align-items: center;
      gap: 8px;
      flex-shrink: 0;
      align-self: flex-start;
      margin-top: 2px;
    }
  }
}

/* 确保所有表格单元格居中对齐 */
.button-page-content :deep(.el-table__body-wrapper .el-table__cell) {
  text-align: center !important;
}

.button-page-content :deep(.el-table__header-wrapper .el-table__cell) {
  text-align: center !important;
}
</style>
