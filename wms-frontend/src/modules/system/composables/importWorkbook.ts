import * as XLSX from 'xlsx'

export interface ImportColumnMeta {
  field: string
  label: string
  required: boolean
  controlTypeCode?: string
}

export interface ImportRowResult {
  rowNumber: number
  valid: boolean
  errors: string[]
  values: Record<string, string>
}

export interface DataImportResponse {
  totalRows: number
  validRows: number
  errorRows: number
  importedCount: number
  truncated: boolean
  columns: ImportColumnMeta[]
  rows: ImportRowResult[]
}

export function buildErrorExportRows(
  columns: ImportColumnMeta[],
  rows: ImportRowResult[]
): Record<string, string | number>[] {
  return rows
    .filter(row => !row.valid)
    .map(row => {
      const record: Record<string, string | number> = {
        原行号: row.rowNumber,
        错误原因: row.errors.join('；')
      }
      for (const col of columns) {
        const header = col.required ? `* ${col.label}` : col.label
        record[header] = row.values?.[col.field] ?? ''
      }
      return record
    })
}

export function downloadErrorWorkbook(
  columns: ImportColumnMeta[],
  rows: ImportRowResult[],
  fileBaseName = '导入错误明细'
): boolean {
  const data = buildErrorExportRows(columns, rows)
  if (!data.length) return false
  const sheet = XLSX.utils.json_to_sheet(data)
  const book = XLSX.utils.book_new()
  XLSX.utils.book_append_sheet(book, sheet, '错误明细')
  XLSX.writeFile(book, `${fileBaseName}_错误明细.xlsx`)
  return true
}
