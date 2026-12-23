import { tableSort, type SortChange } from '@/modules/system/composables/tableSort'
import { showFailure } from '@/utils/requestError'
import { ref, type Ref } from 'vue'
import { ElMessage } from 'element-plus'
import type { ColumnConfig, DetailTableConfig } from '../types/menuConfig'
import { queryPage } from './pageData'
import { buildParentData } from './pageFilters'
import { DEFAULT_PAGE_SIZE } from './pageSize'

type Row = Record<string, any>
interface Options {
  tables: Ref<DetailTableConfig[]>
  parent: () => Row | null
  menuId: () => string | undefined
  treeDetails?: Ref<boolean>
  dialog?: () => { parentButtonCode?: string; locale: string }
}

export function normalizeRows(rows: Row[]) {
  return rows.map(row => {
    const result: Row = {}
    for (const [key, value] of Object.entries(row)) {
      result[key] = typeof value === 'boolean' ? Number(value) : value
    }
    return result
  })
}

const auditFields = new Set(['deleted', 'create_by', 'update_by', 'update_time', 'create_time'])

export function useDetailRows({ tables, parent, menuId, treeDetails, dialog }: Options) {
  const rows = ref<Record<number, Row[]>>({})
  const loading = ref<Record<number, boolean>>({})
  const selection = ref<Record<number, Row[]>>({})
  const current = ref<Record<number, Row>>({})
  const autoColumns = ref<Record<number, ColumnConfig[]>>({})
  const pagination = ref<Record<number, { current: number; size: number; total: number; pages: number }>>({})
  const sorts = ref<Record<number, ReturnType<typeof tableSort>>>({})
  const pending = new Map<number, symbol>()

  function init(index: number) {
    return pagination.value[index] = {
      current: 1, size: tables.value[index]?.defaultPageSize || DEFAULT_PAGE_SIZE, total: 0, pages: 0
    }
  }

  function reset() {
    pending.clear()
    rows.value = {}
    loading.value = {}
    current.value = {}
    selection.value = {}
    autoColumns.value = {}
    for (const page of Object.values(pagination.value)) {
      page.current = 1
      page.total = page.pages = 0
    }
  }

  async function load(index: number) {
    const table = tables.value[index]
    const row = parent()
    if (!table?.sqlText || !row || (treeDetails?.value && index === 0)) return
    const token = Symbol()
    pending.set(index, token)
    rows.value[index] = []
    selection.value[index] = []
    delete current.value[index]
    loading.value[index] = true
    const page = pagination.value[index] ?? init(index)
    try {
      if (treeDetails?.value && (!table.dataMapping?.length ||
        table.dataMapping.some(mapping => row[mapping.sourceField] == null))) {
        ElMessage.warning('请检查从表关联字段：' + (table.tableLabel || index))
        return
      }
      const pageSize = page.size
      const result = await queryPage({
        menuId: menuId() || '', detailTableIndex: index,
        parentData: dialog ? { ...row, ...row.data } : buildParentData(row, table.dataMapping),
        pageNum: page.current, pageSize,
        sortField: sorts.value[index]?.sortField || table.sortField,
        sortOrder: sorts.value[index]?.sortOrder || (table.sortOrder?.toUpperCase() === 'DESC' ? 'DESC' : 'ASC'),
        ...(dialog ? { ...dialog(), params: {} } : {})
      })
      if (pending.get(index) !== token) return
      if (dialog) {
        // 弹窗只保留配置列，不混入父表字段。
        const fields = new Set(table.columnList?.map(col => col.field))
        rows.value[index] = result.records.map(record =>
          Object.fromEntries(Object.entries(record).filter(([key]) => fields.has(key))))
      } else {
        rows.value[index] = normalizeRows(result.records)
        if (!table.columnList?.length) {
          autoColumns.value[index] = Object.keys(result.records[0] ?? {})
            .filter(field => !auditFields.has(field))
            .map(field => ({ field, controlTypeCode: 'ControlType_TextBox', isHidden: false }))
        }
      }
      pagination.value[index] = {
        current: dialog ? page.current : result.current, size: dialog ? pageSize : result.size,
        total: result.total, pages: Number(result.pages || 0)
      }
    } catch (error: any) {
      if (pending.get(index) !== token) return
      page.total = page.pages = 0
      autoColumns.value[index] = []
      if (dialog) showFailure(error, '加载数据失败')
    } finally {
      if (pending.get(index) === token) {
        pending.delete(index)
        loading.value[index] = false
      }
    }
  }

  async function loadAll() {
    await Promise.all(tables.value.map((_, index) => load(index)))
  }

  function changeSize(index: number, size: number) {
    const page = pagination.value[index] ?? init(index)
    page.size = size
    return changePage(index, 1)
  }

  function changePage(index: number, number: number) {
    const page = pagination.value[index] ?? init(index)
    page.current = number
    return load(index)
  }

  function changeSort(index: number, event: SortChange) {
    sorts.value[index] = tableSort(event)
    return changePage(index, 1)
  }

  return { rows, loading, sorts, changeSort, selection, current, autoColumns, pagination, init, reset, load, loadAll, changeSize, changePage }
}
