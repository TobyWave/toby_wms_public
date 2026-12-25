import { describe, expect, it } from 'vitest'
import { buildErrorExportRows } from './importWorkbook'

describe('importWorkbook', () => {
  it('仅提取校验失败的行并保留原行号、错误原因与字段值', () => {
    const columns = [
      { field: 'code', label: '编码', required: true },
      { field: 'qty', label: '数量', required: false }
    ]
    const rows = [
      { rowNumber: 2, valid: true, errors: [], values: { code: 'A01', qty: '10' } },
      { rowNumber: 3, valid: false, errors: ['编码不能为空', '数量必须是有效数字'], values: { code: '', qty: 'x' } }
    ]
    expect(buildErrorExportRows(columns, rows)).toEqual([
      {
        原行号: 3,
        错误原因: '编码不能为空；数量必须是有效数字',
        '* 编码': '',
        数量: 'x'
      }
    ])
  })
})
