import request from '@/utils/request'
import type { LargeDataExportRequest } from './menu'

export interface ExportTask {
  id: string
  taskName: string
  status: 'pending' | 'processing' | 'completed' | 'failed' | 'cancelled'
  exportedCount: number
  totalCount: number
  errorMessage?: string
  createdTime: string
}

const url = '/sys/export-tasks'
export const exportTaskApi = {
  list: () => request.get<ExportTask[], ExportTask[]>(url),
  submit: (data: LargeDataExportRequest) => request.post<string, string>(url, data),
  retry: (id: string) => request.post<string, string>(url + '/' + id + '/retry'),
  cancel: (id: string) => request.post(url + '/' + id + '/cancel'),
  remove: (id: string) => request.delete(url + '/' + id),
  download: (id: string) => request.get<Blob, Blob>(url + '/' + id + '/download', {
    responseType: 'blob', timeout: 180000
  })
}

export async function downloadWorkbook(blob: Blob, name: string) {
  if (blob.type.includes('json')) throw new Error(JSON.parse(await blob.text()).message || '下载失败')
  const url = URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = url
  link.download = name + '.xlsx'
  link.click()
  setTimeout(() => URL.revokeObjectURL(url), 1000)
}
