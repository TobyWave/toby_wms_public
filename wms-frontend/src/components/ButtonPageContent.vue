<template>
  <div class="button-page-content">
    <!-- 工具栏按钮 -->
    <div v-if="toolbarButtons.length > 0" class="toolbar-actions">
      <el-button
        v-for="btn in toolbarButtons"
        :key="btn.buttonCode"
        :icon="btn.icon"
        :type="getButtonType(btn.typeCode)"
        @click="handleToolbarButtonClick(btn)"
      >
        {{ btn.buttonName }}
      </el-button>
    </div>

    <el-table
      :data="tableData"
      :border="true"
      :stripe="true"
      v-loading="loading"
      @selection-change="handleSelectionChange"
    >
      <!-- 复选框列 -->
      <el-table-column
        v-if="pageConfig.enableCheckbox === 1"
        type="selection"
        width="55"
      />

      <!-- 动态列 -->
      <el-table-column
        v-for="col in columns"
        :key="col.field"
        :prop="col.field"
        :label="col.label || col.field"
        :width="col.width"
        :sortable="col.isSortable ? 'custom' : false"
        :align="col.align || 'left'"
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
            {{ btn.buttonName }}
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
import { ElMessage } from 'element-plus'
import { menuApi } from '@/modules/system/api/menu'
import type { ButtonPageConfig, ButtonConfig } from '@/modules/system/api/menu'

interface Props {
  pageConfig: ButtonPageConfig
  parentData: any
}

const props = defineProps<Props>()
const emit = defineEmits(['close'])

// 响应式数据
const loading = ref(false)
const tableData = ref<any[]>([])
const currentPage = ref(1)
const pageSize = ref(props.pageConfig.defaultPageSize || 20)
const total = ref(0)
const selectedRows = ref<any[]>([])

// 列配置
const columns = computed(() => {
  return props.pageConfig.columnList || []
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
          params[mapping.targetField] = props.parentData[mapping.sourceField]
        }
      })
    }
  }

  return params
}

// SQL占位符替换
const replaceSqlPlaceholders = (sql: string, params: Record<string, any>) => {
  let result = sql
  Object.entries(params).forEach(([key, value]) => {
    const regex = new RegExp(`\\{\\{?${key}\\}?\\}`, 'g')
    result = result.replace(regex, String(value))
  })
  return result
}

// 构建带WHERE条件的SQL
const buildSqlWithWhere = (baseSql: string, params: Record<string, any>) => {
  if (!baseSql || Object.keys(params).length === 0) {
    return baseSql
  }

  const trimmedSql = baseSql.trim()
  const upperSql = trimmedSql.toUpperCase()

  // 检查SQL是否已包含WHERE子句
  const hasWhere = /\bWHERE\b/i.test(trimmedSql)

  // 构建WHERE条件
  const conditions = Object.keys(params).map(key => `${key} = #{${key}}`)
  const whereClause = conditions.join(' AND ')

  if (hasWhere) {
    // 已有WHERE，直接替换占位符
    return replaceSqlPlaceholders(trimmedSql, params)
  } else {
    // 没有WHERE，添加WHERE子句
    return `${trimmedSql} WHERE ${whereClause}`
  }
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
      menuId: '', // 弹窗页面没有独立的menuId
      sql: sql,
      pageNum: currentPage.value,
      pageSize: pageSize.value,
      params: params,
      sortField: props.pageConfig.sortField,
      sortOrder: (props.pageConfig.sortOrder || 'asc').toUpperCase() as any
    })

    tableData.value = response.records || []
    total.value = response.total || 0
  } catch (error: any) {
    ElMessage.error(error.message || '加载数据失败')
  } finally {
    loading.value = false
  }
}

// 格式化单元格值
const formatCellValue = (row: any, col: any) => {
  const value = row[col.field]
  if (value === null || value === undefined) return ''

  // 处理下拉框等数据源
  if (col.dataSource) {
    try {
      const dataSource = JSON.parse(col.dataSource)
      const found = dataSource.find((item: any) => item.value === value)
      return found ? found.label : value
    } catch {
      return value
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
  ElMessage.info(`点击按钮: ${btn.buttonName}`)
  // TODO: 根据按钮类型执行相应操作
}

// 行按钮点击
const handleRowButtonClick = async (btn: ButtonConfig, row: any) => {
  ElMessage.info(`点击按钮: ${btn.buttonName}`)
  // TODO: 根据按钮类型执行相应操作
}

// 初始化
onMounted(() => {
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
</style>
