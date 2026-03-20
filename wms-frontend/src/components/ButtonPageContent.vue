<template>
  <div class="button-page-content" :class="{ 'is-fullscreen': props.isFullscreen }">
    <!-- 工具栏按钮 -->
    <div v-if="toolbarButtons.length > 0" class="toolbar-actions">
      <el-button
        v-for="btn in toolbarButtons"
        :key="btn.buttonCode"
        :icon="btn.icon"
        :type="getButtonType(btn.typeCode)"
        @click="handleToolbarButtonClick(btn)"
      >
        {{ getButtonLabel(btn) }}
      </el-button>
    </div>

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
                class="date-range-picker"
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
                class="datetime-range-picker"
              />
              <!-- 下拉框（仅当配置了数据源时才显示选项） -->
              <el-select
                v-else-if="(col.controlTypeCode === 'ControlType_Select') && col.dataSource"
                v-model="searchForm[col.field]"
                :placeholder="`请选择${getColumnLabelForForm(col)}`"
                clearable
                class="form-select"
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
                class="form-select"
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
                class="form-input-number"
              />
              <!-- 文本框（兜底） -->
              <el-input
                v-else
                v-model="searchForm[col.field]"
                :placeholder="`请输入${getColumnLabelForForm(col)}`"
                clearable
                class="form-input"
              />
            </el-form-item>
          </template>
        </el-form>

        <!-- 右侧按钮组 -->
        <div class="search-actions">
          <!-- 查询和重置按钮 -->
          <el-button @click="handleReset">
            刷新
          </el-button>
          <el-button type="primary" @click="handleSearch">
            查询
          </el-button>
        </div>
      </div>
    </el-card>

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
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { menuApi } from '@/modules/system/api/menu'
import type { ButtonPageConfig, ButtonConfig } from '@/modules/system/api/menu'
import { useLocaleStore } from '@/store/modules/locale'

interface Props {
  pageConfig: ButtonPageConfig
  parentData: any
  /** 多语言配置 */
  i18nConfig?: Record<string, any>
  /** 按钮代码（用于查找对应的翻译） */
  buttonCode?: string
  /** 是否全屏 */
  isFullscreen?: boolean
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
    console.log('[ButtonPageContent] getColumnLabel - buttonCode:', props.buttonCode, 'buttonI18n:', buttonI18n)
    const columnI18n = buttonI18n?.dialogConfig?.columns?.[col.field]
    console.log('[ButtonPageContent] getColumnLabel - col.field:', col.field, 'columnI18n:', columnI18n)
    const translatedLabel = getI18nText(columnI18n?.label)
    console.log('[ButtonPageContent] getColumnLabel - translatedLabel:', translatedLabel)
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

    console.log('[ButtonPageContent] 解析后的数据映射:', mappings)
    console.log('[ButtonPageContent] 父页面数据:', props.parentData)

    if (Array.isArray(mappings) && mappings.length > 0) {
      mappings.forEach((mapping: any) => {
        console.log('[ButtonPageContent] 处理映射:', mapping)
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
              console.log('[ButtonPageContent] 不区分大小写匹配到字段:', mapping.sourceField, '->', matchedKey)
            }
          }

          console.log('[ButtonPageContent] 源字段值:', mapping.sourceField, '=', sourceValue)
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

  console.log('[ButtonPageContent] 最终构建的查询参数:', params)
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
    console.log('[ButtonPageContent] 开始加载数据:', {
      pageConfig: props.pageConfig,
      parentData: props.parentData,
      i18nConfig: props.i18nConfig,
      buttonCode: props.buttonCode
    })

    const params = buildQueryParams()
    console.log('[ButtonPageContent] 构建的查询参数:', params)

    let sql = props.pageConfig.sqlText || ''
    console.log('[ButtonPageContent] 原始SQL:', sql)

    // 如果有数据映射参数，自动添加WHERE条件
    if (sql && Object.keys(params).length > 0) {
      sql = buildSqlWithWhere(sql, params)
      console.log('[ButtonPageContent] 添加WHERE后的SQL:', sql)
      // 然后替换占位符为实际值
      sql = replaceSqlPlaceholders(sql, params)
      console.log('[ButtonPageContent] 替换占位符后的SQL:', sql)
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

    console.log('[ButtonPageContent] 查询结果:', response)
    const responseData = (response as any).data || response
    tableData.value = responseData.records || []
    total.value = responseData.total || 0
    console.log('[ButtonPageContent] 处理后的数据:', { tableData: tableData.value, total: total.value })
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
  console.log('[ButtonPageContent] 数据源预加载完成:', dataSourceCache.value)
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
      console.log('[ButtonPageContent] 字典数据源:', dictCode)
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
    'ButtonType_DeleteButton': 'danger',
    'ButtonType_ExportButton': 'success'
  }
  return typeMap[typeCode] || 'default'
}

// 选择变化
const handleSelectionChange = (selection: any[]) => {
  selectedRows.value = selection
}

// 排序变化
const handleSortChange = (sortData: { column: any; prop: string; order: string | null }) => {
  console.log('[ButtonPageContent] 排序变化:', sortData)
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
const handleToolbarButtonClick = async (btn: ButtonConfig) => {
  console.log('[ButtonPageContent] 工具栏按钮点击:', btn)
  ElMessage.info(`点击按钮: ${btn.buttonName}`)
  // TODO: 根据按钮类型执行相应操作
}

// 行按钮点击
const handleRowButtonClick = async (btn: ButtonConfig, row: any) => {
  console.log('[ButtonPageContent] 行按钮点击:', btn, row)
  ElMessage.info(`点击按钮: ${btn.buttonName}`)
  // TODO: 根据按钮类型执行相应操作
}

// 初始化
onMounted(async () => {
  console.log('[ButtonPageContent] onMounted - props:', {
    pageConfig: props.pageConfig,
    i18nConfig: props.i18nConfig,
    buttonCode: props.buttonCode,
    isFullscreen: props.isFullscreen
  })

  // 预加载数据源
  await preloadDataSources()

  // 加载数据
  loadData()
})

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
}

.search-card :deep(.el-card__body) {
  padding: 8px 12px;
}

.search-form-wrapper {
  display: flex;
  align-items: flex-start;
  gap: 8px;
}

.search-form-wrapper .search-form {
  flex: 1;
  min-width: 0;
}

.search-form-wrapper :deep(.el-form) {
  display: flex;
  flex-wrap: wrap;
  align-items: flex-start;
}

.search-form-wrapper :deep(.el-form-item) {
  margin-bottom: 10px;
  margin-right: 10px;
  display: inline-flex;
}

.search-form-wrapper :deep(.el-form-item .el-form-item__label) {
  width: auto;
  min-width: 50px;
  max-width: 100px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  padding-right: 8px;
}

.search-form-wrapper :deep(.el-form-item .el-form-item__content) {
  width: 140px;
}

/* 日期范围选择器 */
.search-form-wrapper :deep(.date-range-picker) {
  width: 200px;
}

.search-form-wrapper :deep(.datetime-range-picker) {
  width: 320px;
}

/* 下拉框 */
.search-form-wrapper :deep(.form-select) {
  width: 140px;
}

/* 数字输入框 */
.search-form-wrapper :deep(.form-input-number) {
  width: 140px;
}

/* 文本输入框 */
.search-form-wrapper :deep(.form-input) {
  width: 140px;
}

.search-form-wrapper :deep(.el-form-item.date-range-item .el-form-item__content) {
  width: auto;
}

.search-form-wrapper .search-actions {
  display: flex;
  gap: 8px;
  align-items: flex-start;
  flex-shrink: 0;
}

/* 确保所有表格单元格居中对齐 */
.button-page-content :deep(.el-table__body-wrapper .el-table__cell) {
  text-align: center !important;
}

.button-page-content :deep(.el-table__header-wrapper .el-table__cell) {
  text-align: center !important;
}

/* 全屏时优化查询栏布局 */
.button-page-content.is-fullscreen :deep(.search-form-wrapper .el-form-item) {
  margin-bottom: 8px;
  margin-right: 8px;
}

.button-page-content.is-fullscreen :deep(.search-form-wrapper .el-form-item .el-form-item__label) {
  max-width: 120px;
}

.button-page-content.is-fullscreen :deep(.search-form-wrapper .el-form-item .el-form-item__content) {
  width: 160px;
}

.button-page-content.is-fullscreen :deep(.date-range-picker) {
  width: 220px;
}

.button-page-content.is-fullscreen :deep(.datetime-range-picker) {
  width: 360px;
}

.button-page-content.is-fullscreen :deep(.form-select),
.button-page-content.is-fullscreen :deep(.form-input-number),
.button-page-content.is-fullscreen :deep(.form-input) {
  width: 160px;
}
</style>
