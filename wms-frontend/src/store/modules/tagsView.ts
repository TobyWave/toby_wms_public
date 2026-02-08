import { defineStore } from 'pinia'
import { ref } from 'vue'

export interface TagView {
  path: string
  name: string
  title: string
  query?: Record<string, any>
  params?: Record<string, any>
  affix?: boolean
  meta?: any
}

export const useTagsViewStore = defineStore('tagsView', () => {
  // 访问过的页面列表
  const visitedViews = ref<TagView[]>([])

  // 缓存的页面列表（用于keep-alive）
  const cachedViews = ref<string[]>([])

  // 添加访问过的页面
  const addVisitedView = (view: TagView) => {
    if (visitedViews.value.some(v => v.path === view.path)) {
      // 如果已存在，更新标题（可能语言切换了）
      const existing = visitedViews.value.find(v => v.path === view.path)
      if (existing) {
        existing.title = view.title
      }
      return
    }

    const newView = {
      path: view.path,
      name: view.name,
      title: view.title,
      query: view.query,
      params: view.params,
      affix: view.affix,
      meta: view.meta
    }

    // 固定标签插入到前面，普通标签追加到后面
    if (view.affix) {
      // 找到第一个非固定标签的位置
      const firstNonAffixIndex = visitedViews.value.findIndex(v => !v.affix)
      if (firstNonAffixIndex === -1) {
        visitedViews.value.push(newView)
      } else {
        visitedViews.value.splice(firstNonAffixIndex, 0, newView)
      }
    } else {
      visitedViews.value.push(newView)
    }
  }

  // 添加缓存页面
  const addCachedView = (view: TagView) => {
    if (cachedViews.value.includes(view.name)) return
    if (view.meta?.keepAlive) {
      cachedViews.value.push(view.name)
    }
  }

  // 添加视图（访问过的+缓存）
  const addView = (view: TagView) => {
    addVisitedView(view)
    addCachedView(view)
  }

  // 删除访问过的页面
  const delVisitedView = (view: TagView) => {
    return new Promise<TagView[]>(resolve => {
      for (const [i, v] of visitedViews.value.entries()) {
        if (v.path === view.path) {
          visitedViews.value.splice(i, 1)
          break
        }
      }
      resolve([...visitedViews.value])
    })
  }

  // 删除缓存页面
  const delCachedView = (view: TagView) => {
    return new Promise<string[]>(resolve => {
      const index = cachedViews.value.indexOf(view.name)
      index !== -1 && cachedViews.value.splice(index, 1)
      resolve([...cachedViews.value])
    })
  }

  // 删除视图（访问过的+缓存）
  const delView = (view: TagView) => {
    return new Promise(resolve => {
      delVisitedView(view)
      delCachedView(view)
      resolve({
        visitedViews: [...visitedViews.value],
        cachedViews: [...cachedViews.value]
      })
    })
  }

  // 删除其他页面
  const delOthersViews = (view: TagView) => {
    return new Promise<TagView[]>(resolve => {
      visitedViews.value = visitedViews.value.filter(v => v.path === view.path)
      resolve([...visitedViews.value])
    })
  }

  // 删除所有页面
  const delAllViews = () => {
    return new Promise<TagView[]>(resolve => {
      visitedViews.value = []
      resolve([...visitedViews.value])
    })
  }

  // 删除左侧页面
  const delLeftViews = (view: TagView) => {
    return new Promise<TagView[]>(resolve => {
      const currentIndex = visitedViews.value.findIndex(v => v.path === view.path)
      if (currentIndex === -1) {
        resolve([...visitedViews.value])
        return
      }
      visitedViews.value = visitedViews.value.filter((item, index) => {
        return index >= currentIndex || item.path === view.path
      })
      resolve([...visitedViews.value])
    })
  }

  // 删除右侧页面
  const delRightViews = (view: TagView) => {
    return new Promise<TagView[]>(resolve => {
      const currentIndex = visitedViews.value.findIndex(v => v.path === view.path)
      if (currentIndex === -1) {
        resolve([...visitedViews.value])
        return
      }
      visitedViews.value = visitedViews.value.filter((item, index) => {
        return index <= currentIndex || item.path === view.path
      })
      resolve([...visitedViews.value])
    })
  }

  // 更新访问过的页面
  const updateVisitedView = (view: TagView) => {
    for (let v of visitedViews.value) {
      if (v.path === view.path) {
        v = Object.assign(v, view)
        break
      }
    }
  }

  return {
    visitedViews,
    cachedViews,
    addView,
    addVisitedView,
    addCachedView,
    delView,
    delVisitedView,
    delCachedView,
    delOthersViews,
    delAllViews,
    delLeftViews,
    delRightViews,
    updateVisitedView
  }
})
