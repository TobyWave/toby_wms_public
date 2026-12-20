import { ref, toRaw } from 'vue'
import type { MenuConfig } from '@/modules/system/api/menu'

export function createMenuConfigCache(load: (id: string) => Promise<MenuConfig>) {
  const menuConfigs = ref<Record<string, MenuConfig>>({})
  const pending = new Map<string, Promise<MenuConfig>>()

  function invalidateMenuConfig(id?: string) {
    if (id == null) {
      menuConfigs.value = {}
      pending.clear()
    } else {
      delete menuConfigs.value[id]
      pending.delete(String(id))
    }
  }

  async function getMenuConfig(menuId: string) {
    const id = String(menuId)
    if (!Object.prototype.hasOwnProperty.call(menuConfigs.value, id)) {
      let request = pending.get(id)
      if (!request) {
        const task = load(id).then(config => {
          // 会话变更、配置保存或更新的请求都可能使旧响应失效。
          if (pending.get(id) !== task) throw new Error('菜单配置请求已失效')
          menuConfigs.value[id] = config
          return config
        }).finally(() => {
          if (pending.get(id) === task) pending.delete(id)
        })
        pending.set(id, task)
        request = task
      }
      await request
    }
    // 渲染器会修改列、按钮和翻译，不将这些修改带入其他页签。
    const config = menuConfigs.value[id]
    if (!config) throw new Error('菜单配置请求已失效')
    return structuredClone(toRaw(config))
  }

  return { menuConfigs, invalidateMenuConfig, getMenuConfig }
}
