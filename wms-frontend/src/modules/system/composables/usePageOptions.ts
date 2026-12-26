import { ref } from 'vue'
import { createDictionaryLoader } from '@/utils/dictionaryLoader'
import { isSqlDataSource } from '@/utils/lowCodeHelpers'
import { displayDateTime } from '@/utils/displayDateTime'
import { menuApi, type ButtonFormFieldConfig, type ColumnConfig, type DetailTableConfig } from '../api/menu'

interface SourceScope {
  menuId: string
  parentButtonCode?: string
  parentData?: Record<string, any>
  main: ColumnConfig[]
  details: DetailTableConfig[]
  tree?: boolean
  dialog?: boolean
}

interface ButtonSourceTarget {
  buttonCode?: string
  typeCode?: string
  formFields?: string
}

const SELECT_CONTROLS = new Set([
  'ControlType_Select',
  'ControlType_MultiSelect',
  'ControlType_TreeSelect',
  'ControlType_MultiTreeSelect'
])

function parseButtonFields(formFields?: string): ButtonFormFieldConfig[] {
  if (!formFields?.trim()) return []
  try {
    const parsed = JSON.parse(formFields)
    return Array.isArray(parsed) ? parsed : []
  } catch {
    return []
  }
}

function toOption(item: Record<string, any>) {
  const option: Record<string, any> = {
    id: item.id ?? item.value ?? item.code,
    text: item.text ?? item.label ?? item.name ?? item.description
  }
  if (item.parentValue !== undefined) option.parentValue = item.parentValue
  if (item.disabled !== undefined) option.disabled = Boolean(item.disabled)
  return option
}

export function usePageOptions(getScope: () => SourceScope) {
  const cache = ref<Record<string, any[]>>({})
  const loadDictionary = createDictionaryLoader()
  const buttonVersions = new Map<string, number>()
  const key = (field: string, index?: number) => index == null ? field : `detail:${index}:${field}`
  const buttonKey = (buttonCode: string, field: string, index?: number) => `btn:${index ?? 'main'}:${buttonCode}:${field}`
  const options = (field: string, index?: number) => cache.value[key(field, index)] || []
  const buttonOptions = (buttonCode: string | undefined, field: string, index?: number) => {
    if (buttonCode) {
      const name = buttonKey(buttonCode, field, index)
      if (Object.prototype.hasOwnProperty.call(cache.value, name)) {
        return cache.value[name]
      }
    }
    return options(field, index)
  }

  async function load(
    scope: SourceScope,
    source: string,
    columnField: string,
    detailTableIndex?: number,
    buttonCode?: string,
    parentData?: Record<string, any>
  ) {
    if (isSqlDataSource(source)) {
      const effectiveParentData = parentData ?? scope.parentData
      const response = await menuApi.queryDataSource({
        menuId: scope.menuId,
        parentButtonCode: scope.parentButtonCode,
        detailTableIndex,
        buttonCode,
        columnField,
        ...(effectiveParentData ? { parentData: effectiveParentData } : {})
      })
      const items = Array.isArray(response) ? response : response.data
      return items.map(toOption)
    }
    if (source.startsWith('[')) {
      const items = JSON.parse(source)
      return items.map(toOption)
    }
    if (scope.dialog && source.startsWith('{')) return JSON.parse(source)
    return loadDictionary(source)
  }

  async function preload() {
    const scope = getScope()
    const target = cache.value
    const tasks: Promise<void>[] = []
    function add(columns: ColumnConfig[], detailTableIndex?: number) {
      for (const col of columns) {
        const source = col.dataSource?.trim()
        if (!source || (!scope.dialog && !SELECT_CONTROLS.has(col.controlTypeCode))) continue
        const name = key(col.field, detailTableIndex)
        if (target[name]?.length) continue
        tasks.push(load(scope, source, col.field, detailTableIndex).then(items => {
          target[name] = items
        }, () => { target[name] = [] }))
      }
    }

    add(scope.main)
    scope.details.forEach((table, index) => add(table.columnList || [], index))
    await Promise.all(tasks)
    // 树表首个从表的搜索框和行内编辑沿用不带前缀的字段名。
    if (scope.tree) {
      for (const col of scope.details[0]?.columnList || []) {
        const items = target[key(col.field, 0)]
        if (items) target[col.field] = items
      }
    }
  }

  async function loadButton(button?: ButtonSourceTarget | null, detailTableIndex?: number, parentData?: Record<string, any>) {
    const buttonCode = button?.buttonCode || button?.typeCode
    if (!buttonCode) return
    const fields = parseButtonFields(button?.formFields)
    if (!fields.length) return
    const scope = getScope()
    const target = cache.value
    const tasks: Promise<void>[] = []
    for (const col of fields) {
      const source = col.dataSource?.trim()
      if (!col.field || !source || !col.controlTypeCode || !SELECT_CONTROLS.has(col.controlTypeCode)) continue
      const name = buttonKey(buttonCode, col.field, detailTableIndex)
      if (!Object.prototype.hasOwnProperty.call(target, name)) {
        target[name] = []
      }
      const version = (buttonVersions.get(name) || 0) + 1
      buttonVersions.set(name, version)
      tasks.push(load(scope, source, col.field, detailTableIndex, buttonCode, parentData).then(items => {
        if (buttonVersions.get(name) === version) target[name] = items
      }, () => {
        if (buttonVersions.get(name) === version && !target[name]?.length) target[name] = []
      }))
    }
    await Promise.all(tasks)
  }

  function label(field: string, value: any, index?: number) {
    if (value == null || value === '') return ''
    const item = options(field, index).find(i => String(i.id) === String(value) || i.id == value)
    return item ? item.text : value
  }

  function format(row: Record<string, any>, col: ColumnConfig, index?: number) {
    const value = row[col.field]
    if (value == null) return ''
    if (col.controlTypeCode === 'ControlType_Boolean') {
      const enabled = [1, '1', true].includes(value)
      if (col.useEnabledLabels) return enabled ? '启用' : '禁用'
      return enabled ? '是' : '否'
    }
    const items = options(col.field, index)
    if (col.dataSource && Array.isArray(items)) {
      const found = items.find(item => [item.value, item.id, item.code].some(id => String(id) === String(value)))
      if (found) return found.label || found.text || found.name || found.description
    }
    return displayDateTime(value)
  }

  return {
    preload,
    loadButton,
    options,
    buttonOptions,
    label,
    format,
    reset: () => {
      cache.value = {}
      buttonVersions.clear()
    }
  }
}
