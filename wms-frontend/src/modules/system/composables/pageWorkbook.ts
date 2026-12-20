export function createPageExporter(getDictionaryData: (field: string, index?: number) => any[]) {
  // 导出到Excel
  const exportToExcel = async (data: any, formatEnum: boolean, title?: string) => {
    const XLSX = await import('xlsx')

    // 创建工作簿
    const workbook = XLSX.utils.book_new()

    // 处理主表数据
    const masterSheet = createWorksheet(data.masterData, data.masterColumns, formatEnum, XLSX)
    XLSX.utils.book_append_sheet(workbook, masterSheet, data.masterTableName || '主表')

    // 处理从表数据
    if (data.detailTables && data.detailTables.length > 0) {
      for (const [index, detailTable] of data.detailTables.entries()) {
        // 将分组数据展平为表格
        const flatData: any[] = []
        for (const [, rows] of Object.entries(detailTable.data)) {
          if (Array.isArray(rows)) {
            flatData.push(...rows)
          }
        }

        if (flatData.length > 0) {
          const detailSheet = createWorksheet(flatData, detailTable.columns, formatEnum, XLSX, index)
          XLSX.utils.book_append_sheet(workbook, detailSheet, detailTable.displayName || detailTable.tableName)
        }
      }
    }

    // 生成文件名
    const fileName = `${title || data.masterTableName}_${new Date().getTime()}.xlsx`

    // 导出文件
    XLSX.writeFile(workbook, fileName)
  }

  // 创建工作表
  const createWorksheet = (data: any[], columns: any[], formatEnum: boolean, XLSX: any, index?: number) => {
    // 构建表头
    const headers = columns.map(col => col.label)
    const fields = columns.map(col => col.field)

    // 构建数据行
    const rows = data.map(row => {
      return fields.map(field => {
        let value = row[field]

        // 格式化枚举值
        if (formatEnum && value !== null && value !== undefined) {
          const column = columns.find((col: any) => col.field === field)
          if (column?.controlTypeCode === 'ControlType_Select') {
            // 尝试从字典数据中获取显示文本
            const dictData = getDictionaryData(field, index)
            const dictItem = dictData.find((item: any) => item.id === value)
            if (dictItem) {
              value = dictItem.text
            }
          }
          // 布尔值格式化
          if (typeof value === 'number' && column?.controlTypeCode === 'ControlType_Boolean') {
            value = value === 1 ? '是' : '否'
          }
        }

        return value ?? ''
      })
    })

    // 合并表头和数据
    const wsData = [headers, ...rows]

    // 创建工作表
    return XLSX.utils.aoa_to_sheet(wsData)
  }
  return exportToExcel
}
