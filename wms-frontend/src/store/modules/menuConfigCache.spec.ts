import { expect, it, vi } from 'vitest'
import { createMenuConfigCache } from './menuConfigCache'
import type { MenuConfig } from '@/modules/system/api/menu'

it('预加载和打开页面共享请求，页签独立修改配置', async () => {
  const load = vi.fn(async () => ({ columnList: [{ field: 'sku', controlTypeCode: 'ControlType_TextBox', columnName: 'SKU' }] }))
  const cache = createMenuConfigCache(load)
  const [a, b] = await Promise.all([cache.getMenuConfig('1'), cache.getMenuConfig('1')])
  a.columnList![0].columnName = 'changed'
  expect(b.columnList![0].columnName).toBe('SKU')
  expect((await cache.getMenuConfig('1')).columnList![0].columnName).toBe('SKU')
  expect(load).toHaveBeenCalledTimes(1)
})

it.each(['1', undefined])('配置失效后旧响应不能覆盖新请求或清除其引用 %s', async id => {
  const pending: ((config: MenuConfig) => void)[] = []
  const load = vi.fn(() => new Promise<MenuConfig>(resolve => pending.push(resolve)))
  const cache = createMenuConfigCache(load)
  const stale = cache.getMenuConfig('1')
  cache.invalidateMenuConfig(id)
  const fresh = cache.getMenuConfig('1')
  pending[0]({ defaultPageSize: 1 })
  await expect(stale).rejects.toThrow('已失效')
  const shared = cache.getMenuConfig('1')
  expect(load).toHaveBeenCalledTimes(2)
  pending[1]({ defaultPageSize: 20 })
  expect(await fresh).toEqual(await shared)
  expect(cache.menuConfigs.value['1'].defaultPageSize).toBe(20)
})

it('请求失败后允许重试', async () => {
  const load = vi.fn().mockRejectedValueOnce(new Error('offline')).mockResolvedValueOnce({})
  const cache = createMenuConfigCache(load)
  await expect(cache.getMenuConfig('1')).rejects.toThrow('offline')
  await expect(cache.getMenuConfig('1')).resolves.toEqual({})
})
