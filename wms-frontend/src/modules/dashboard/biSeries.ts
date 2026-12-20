import { shallowReactive, watch, onActivated, onDeactivated, ref } from 'vue'
import { biSourceApi, type BiData } from './api/biSource'
import type { ChartConfig } from './types/dashboard-config'

interface Snapshot { data?: BiData; error?: string }

export function mapSource(chart: ChartConfig, state?: Snapshot) {
  const { labelField, valueField, unit } = chart.option
  const data = state?.data
  if (!data) return { message: state?.error || '正在读取数据…' }
  const numeric = data.fields.some(f => f.name === valueField && f.numeric)
  if (!numeric || (chart.type !== 'number' && !data.fields.some(f => f.name === labelField))) {
    return { message: '查询字段已变化，请重新映射' }
  }
  if (!data.rows.length) return { message: '暂无数据' }
  if (chart.type === 'number') {
    const value = data.rows[0][valueField]
    return { value: value == null ? '—' : value, unit: value == null ? '' : unit }
  }
  const points = data.rows.map(row => ({
    name: String(row[labelField] ?? '—'), value: row[valueField] == null ? null : Number(row[valueField])
  }))
  return { data: points, xData: points.map(p => p.name), yData: points.map(p => p.value),
    truncated: data.truncated, unit }
}

// 同一大屏的多张图共用一个轮询任务。响应返回后再计时，避免慢查询重叠。
export function useBiSeries(charts: () => ChartConfig[]) {
  const states = shallowReactive(new Map<string, Snapshot>())
  const active = ref(true)
  onDeactivated(() => { active.value = false })
  onActivated(() => { active.value = true })
  watch(() => active.value ? JSON.stringify([...new Set(charts().map(c => c.dataSourceId).filter(Boolean))].sort()) : '[]',
    (key, _, cleanup) => {
      const ids: string[] = JSON.parse(key)
      const timers = new Map<string, number>()
      let stopped = false
      async function update(id: string) {
        let seconds = 30
        try {
          const data = await biSourceApi.data(id)
          if (stopped) return
          states.set(id, { data })
          seconds = Math.max(5, data.refreshInterval || 30)
        } catch {
          if (!stopped) states.set(id, { error: '数据源不可用或无权限' })
        }
        if (!stopped) timers.set(id, window.setTimeout(() => update(id), seconds * 1000))
      }
      ids.forEach(update)
      cleanup(() => {
        stopped = true
        timers.forEach(timer => window.clearTimeout(timer))
        states.clear()
      })
    }, { immediate: true })
  return states
}
