import request from '@/utils/request'

export interface BiSource {
  id?: string
  name: string
  sourceCode: string
  accessMenuId: string
  sqlText: string
  refreshInterval: number
  enabled: boolean
}

export interface BiData {
  fields: { name: string; type: string; numeric: boolean }[]
  rows: Record<string, unknown>[]
  refreshInterval: number
  truncated: boolean
}

const url = '/dashboard/sources'
export const biSourceApi = {
  list: () => request.get<BiSource[], BiSource[]>(url),
  test: ({ id, ...data }: BiSource) => request.post<BiData, BiData>(url + '/test', data),
  save: ({ id, ...data }: BiSource) => id
    ? request.put<string, string>(url + '/' + id, data)
    : request.post<string, string>(url, data),
  remove: (id: string) => request.delete(url + '/' + id),
  data: (id: string) => request.get<BiData, BiData>(url + '/' + id + '/data')
}
