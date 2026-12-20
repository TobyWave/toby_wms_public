import { computed, type Ref } from 'vue'
import type { MenuConfig } from '../types/menuConfig'
import { buttonsAt } from './useDetailTable'

type Table = Pick<MenuConfig, 'columnList' | 'buttonList' | 'enableCheckbox'>

export function usePageTableConfig(
  table: Ref<Table | null | undefined>,
  canUse: (id: string) => boolean,
  right?: { hiddenToolbarCode: () => string | undefined }
) {
  const columns = computed(() => table.value?.columnList ?? [])
  const displayColumns = computed(() => columns.value.filter(col => !col.isHidden))
  const searchableColumns = computed(() => columns.value.filter(col =>
    right ? col.isSearchable === true : col.isSearchable))
  const normalSearchColumns = computed(() => searchableColumns.value.filter(col => !col.isAdvancedSearch))
  const advancedSearchColumns = computed(() => columns.value.filter(col => col.isAdvancedSearch === true))

  const buttonBarButtons = computed(() => {
    const hidden = right?.hiddenToolbarCode()
    const buttons = buttonsAt(table.value?.buttonList, 'ButtonBar', canUse)
    return hidden ? buttons.filter(btn => btn.buttonCode !== hidden) : buttons
  })
  const rowButtons = computed(() => buttonsAt(table.value?.buttonList, 'Row', canUse))
  const contextMenuButtons = computed(() => buttonsAt(table.value?.buttonList, 'ContextMenu', canUse))
  const hasBatchOperation = computed(() => {
    const checkbox = table.value?.enableCheckbox
    // 右侧列表显式关闭多选时不按按钮推断，主表保留旧菜单的批量按钮行为。
    if (right && checkbox != null) return checkbox === 1
    return checkbox === 1 || buttonBarButtons.value.some(btn =>
      btn.typeCode === 'ButtonType_BatchEditButton' || btn.typeCode === 'ButtonType_DeleteButton')
  })

  return {
    displayColumns, searchableColumns, normalSearchColumns, advancedSearchColumns,
    buttonBarButtons, rowButtons, contextMenuButtons, hasBatchOperation
  }
}
