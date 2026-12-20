// 表头按单行排开：中文 14px、英文 8px，另加单元格内边距、排序图标和一点余量。
export function columnHeaderWidth(label: string, sortable = true) {
  let text = 0
  for (const char of label || '') text += (char.codePointAt(0) ?? 0) <= 0xff ? 8 : 14
  return text + 24 + (sortable ? 24 : 0) + 12
}

export function columnSize(options: {
  label: string
  width?: string | number
  sortable: boolean
  editingMin?: boolean
  fixedEdit?: boolean
}): { width?: number; minWidth?: number } {
  const header = columnHeaderWidth(options.label, options.sortable)
  const configured = Number(options.width) || 0
  if (options.fixedEdit) return { width: Math.max(configured, 160, header) }
  if (!configured) return { minWidth: options.editingMin ? Math.max(160, header) : header }
  return {
    width: Math.max(configured, header),
    minWidth: options.editingMin ? Math.max(160, header) : undefined
  }
}
