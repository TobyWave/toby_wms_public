import { dictApi, type DictItem } from '@/modules/system/api/dict'
import { dictionaryKey } from './detailOptions'

// 仅在同一页面内合并并发请求，刷新后重新读取字典。
export function createDictionaryLoader() {
  const pending = new Map<string, Promise<DictItem[]>>()
  return async (source: string) => {
    const key = dictionaryKey(source)
    if (!key) return []
    let request = pending.get(key)
    if (!request) {
      request = dictApi.getDictItemsByTypeCode(key).then(response =>
        Array.isArray(response) ? response : response.data
      ).finally(() => pending.delete(key))
      pending.set(key, request)
    }
    return (await request).map(item => ({ id: item.itemValue, text: item.itemName }))
  }
}
