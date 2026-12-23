import { menuApi, type DynamicQueryParams, type LargeDataExportRequest, type PageResult } from '../api/menu'
import { downloadWorkbook } from '../api/exportTask'
import { DEFAULT_PAGE_SIZE } from './pageSize'

export async function queryPage(params: DynamicQueryParams) {
  const response = await menuApi.queryDynamicData(params)
  const page = (response as { data?: PageResult<Record<string, any>> }).data || response
  return {
    ...page,
    records: page.records || [],
    total: Number(page.total || 0),
    current: Number(page.current || 1),
    size: Number(page.size || DEFAULT_PAGE_SIZE)
  }
}

export async function exportWorkbook(params: LargeDataExportRequest, title: string) {
  const blob = await menuApi.exportLargeData(params)
  await downloadWorkbook(blob, title + '_' + Date.now())
}
