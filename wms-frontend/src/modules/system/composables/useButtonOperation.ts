import { sysText } from '@/locales/systemText'
import { showFailure } from '@/utils/requestError'
import { computed, ref, shallowRef } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import type { ButtonConfig, DataMapping } from '../types/menuConfig'
import { hasButtonApi, hasButtonSql, hasButtonStoredProcedure } from './buttonApi'

type Row = Record<string, any>

export function operationMessage(result: any): string | undefined {
  if (!result || typeof result !== 'object') return undefined
  if (typeof result.message === 'string' && result.message.trim()) return result.message
  const record = Array.isArray(result.records) ? result.records[0] : undefined
  if (!record || typeof record !== 'object') return undefined
  for (const key of ['_resultMessage', 'o_msg', 'message']) {
    if (typeof record[key] === 'string' && record[key].trim()) return record[key]
  }
  return undefined
}
interface Operation {
  button: ButtonConfig
  selectedData: Row[]
  title: string
  parentButtonCode?: string
  detailTableIndex?: number
  dataMapping?: DataMapping[]
  fieldLabels?: Record<string, { label?: Record<string, string> }>
  primaryKey?: string
  emptyData?: Row
  confirm?: () => Promise<boolean>
  refresh: () => void | Promise<unknown>
}

interface Options {
  menuId: () => string | undefined
  execute: (button: ButtonConfig, data: Row | Row[], menuId: string,
    detail?: { detailTableIndex: number; dataMapping: DataMapping[] }) => Promise<any>
  t: (key: string, params?: Record<string, number>) => string
}

function checkForm(source?: string) {
  if (!source?.trim()) return '按钮未配置表单字段，请先配置'
  try {
    const fields = JSON.parse(source)
    if (!Array.isArray(fields) || !fields.length) return '按钮表单字段配置为空，请先配置'
  } catch {
    return '按钮表单字段配置格式错误'
  }
}

function needsRowByRowDelete(button: ButtonConfig, rows: Row | Row[]): rows is Row[] {
  if (!Array.isArray(rows) || rows.length <= 1) return false
  if (hasButtonApi(button) || hasButtonStoredProcedure(button)) return false
  if (!hasButtonSql(button)) return false
  return !/\$\{ids\}/i.test(String(button.sqlText || (button as any).url || ''))
}

// 每个页面实例只打开一个操作表单。打开时固定菜单、从表和选中行，提交时不再读取活动页签。
export function useButtonOperation({ menuId, execute, t }: Options) {
  const visible = ref(false)
  const busy = ref(false)
  const pending = shallowRef<Operation & { menuId: string }>()
  const config = computed(() => {
    const op = pending.value
    if (!op) return null
    const { button, menuId, title, selectedData, parentButtonCode, detailTableIndex, fieldLabels } = op
    return { button, menuId, title, selectedData, parentButtonCode, detailTableIndex, fieldLabels,
      submitText: button.formSubmitText || '确定' }
  })

  async function remove(
    button: ButtonConfig, target: Row | Row[], refresh: Operation['refresh'],
    detail?: { detailTableIndex: number; dataMapping: DataMapping[] }
  ) {
    if (busy.value) return
    const id = menuId()
    if (!id) return ElMessage.error(t('message.loadDataFailed'))
    // 确认框展示的条数与最终提交的行必须一致。单行接口仍接收对象。
    const rows = Array.isArray(target) ? [...target] : target
    if (Array.isArray(rows) && !rows.length) return ElMessage.warning(t('message.selectRecords'))
    if (!hasButtonApi(button) && !hasButtonSql(button) && !hasButtonStoredProcedure(button)) {
      return ElMessage.error('未配置删除API或SQL或存储过程')
    }

    busy.value = true
    try {
      const message = Array.isArray(rows) ? t('message.deleteSelected', { n: rows.length }) : t('message.deleteConfirm')
      await ElMessageBox.confirm(message, t('common.operation'), {
        confirmButtonText: t('common.confirm'), cancelButtonText: t('common.cancel'), type: 'warning'
      })
      if (menuId() !== id) return ElMessage.error(t('message.loadDataFailed'))
      let totalDeleted = 0
      let hasTotal = false
      let lastResult: any
      if (needsRowByRowDelete(button, rows)) {
        for (const row of rows) {
          if (menuId() !== id) return ElMessage.error(t('message.loadDataFailed'))
          lastResult = await execute(button, row, id, detail)
          if (lastResult?.total !== undefined) {
            hasTotal = true
            totalDeleted += Number(lastResult.total) || 0
          }
        }
      } else {
        lastResult = await execute(button, rows, id, detail)
        if (lastResult?.total !== undefined) {
          hasTotal = true
          totalDeleted = Number(lastResult.total) || 0
        }
      }
      if (!hasButtonApi(button) && !hasButtonStoredProcedure(button) && hasTotal && totalDeleted === 0) {
        ElMessage.warning(sysText('未删除数据，记录可能正在使用中或已不存在'))
      } else {
        ElMessage.success(operationMessage(lastResult) || t('message.deleteSuccess'))
      }
      if (menuId() === id) await refresh()
    } catch (error: any) {
      if (error !== 'cancel' && error !== 'close') {
        showFailure(error, t('message.operationFailed'))
      }
    } finally {
      busy.value = false
    }
  }

  async function run(op: Operation & { menuId: string }, form?: Row) {
    if (busy.value) return
    busy.value = true
    try {
      if (!form && op.confirm && !await op.confirm()) return
      if (menuId() !== op.menuId) {
        visible.value = false
        ElMessage.error(t('message.loadDataFailed'))
        return
      }

      const { selectedData, detailTableIndex, button } = op
      const detail = detailTableIndex == null ? undefined : {
        detailTableIndex, dataMapping: op.dataMapping ?? []
      }
      let data: Row | Row[] = selectedData.length ? selectedData : op.emptyData ?? {}
      if (form) {
        data = selectedData.length ? {
          selectedIds: selectedData.map(row => row[op.primaryKey || 'id']),
          selectedData, formData: form
        } : form
      }
      const result = await execute(button, data, op.menuId, detail)
      if (form) visible.value = false
      ElMessage.success(operationMessage(result) || t('message.operationSuccess'))
      if (menuId() === op.menuId) await op.refresh()
    } catch (error: any) {
      if (error !== 'cancel' && error !== 'close') {
        showFailure(error, t('message.operationFailed'))
      }
    } finally {
      busy.value = false
    }
  }

  async function start(operation: Operation) {
    if (busy.value) return
    const id = menuId()
    if (!id) return ElMessage.error(t('message.loadDataFailed'))
    const { button, selectedData } = operation
    if (!hasButtonApi(button) && !hasButtonSql(button) && !hasButtonStoredProcedure(button)) {
      return ElMessage.error('未配置操作API或SQL或存储过程')
    }
    if (button.selectionMode !== 'none' && !selectedData.length) {
      return ElMessage.warning(t('message.selectRecords'))
    }
    if (button.selectionMode === 'single' && selectedData.length > 1) {
      return ElMessage.warning(t('message.selectSingle'))
    }

    const op = { ...operation, menuId: id, selectedData: [...selectedData] }
    if (!button.showForm) return run(op)
    const error = checkForm(button.formFields)
    if (error) return ElMessage.error(error)
    pending.value = op
    visible.value = true
  }

  function submit(form: Row) {
    if (visible.value && pending.value) return run(pending.value, form)
  }

  return { visible, busy, config, start, submit, remove }
}
