import { computed, ref } from 'vue'
import type { Notification } from '@/types/notification'

export type NoticeRow = Notification & {
  history?: { count: number; unread: number; expanded: boolean; toggle: () => void }
  earlier?: boolean
}

export function noticePriority(item: Notification) {
  return item.priority
}

export function noticeParts(content: string) {
  return [{ text: content, tone: '' }]
}

// 只折叠有明确业务入口的预警。先筛选再分组，隐藏的未读消息仍单独计数。
export function useNotificationGroups(source: () => Notification[], limit?: number) {
  const expanded = ref(new Set<string>())
  return computed<NoticeRow[]>(() => {
    const groups = new Map<string, Notification[]>()
    const sorted = [...source()].sort((a, b) => Date.parse(b.createdAt) - Date.parse(a.createdAt))
    for (const item of sorted) {
      const target = item.link || item.menuId
      const key = item.type === 'warning' && target
        ? JSON.stringify([item.category, target, item.title]) : 'id:' + item.id
      const group = groups.get(key)
      if (group) group.push(item)
      else groups.set(key, [item])
    }
    const rows: NoticeRow[] = []
    for (const [key, [latest, ...older]] of [...groups].slice(0, limit)) {
      if (!older.length) {
        rows.push(latest)
        continue
      }
      const open = expanded.value.has(key)
      rows.push({ ...latest, history: {
        count: older.length,
        unread: older.filter(n => !n.isRead).length,
        expanded: open,
        toggle: () => {
          if (expanded.value.has(key)) expanded.value.delete(key)
          else expanded.value.add(key)
        }
      } })
      if (open) rows.push(...older.map(n => ({ ...n, earlier: true })))
    }
    return rows
  })
}
