import { expect, it, vi } from 'vitest'
import { effectScope, ref, nextTick } from 'vue'
import { biSourceApi } from './api/biSource'
import { mapSource, useBiSeries } from './biSeries'
import { ChartType, type ChartConfig } from './types/dashboard-config'

vi.mock('vue', async importOriginal => ({
  ...await importOriginal<typeof import('vue')>(), onActivated: vi.fn(), onDeactivated: vi.fn()
}))
vi.mock('./api/biSource', () => ({ biSourceApi: { data: vi.fn() } }))
const chart: ChartConfig = { id: 'a', layoutId: 'a', title: '数量', type: ChartType.BAR, dataSourceId: '1',
  option: { labelField: 'zone', valueField: 'qty', unit: '件' } }
const data = { refreshInterval: 10, truncated: false,
  fields: [{ name: 'zone', type: 'VARCHAR', numeric: false }, { name: 'qty', type: 'BIGINT', numeric: true }],
  rows: [{ zone: 'A', qty: '0' }, { zone: 'B', qty: '25' }] }

it('柱线图和饼图保留 SQL 顺序，数值卡取第一行', () => {
  expect(mapSource(chart, { data })).toMatchObject({ xData: ['A', 'B'], yData: [0, 25],
    data: [{ name: 'A', value: 0 }, { name: 'B', value: 25 }] })
  expect(mapSource({ ...chart, type: ChartType.NUMBER }, { data })).toMatchObject({ value: '0', unit: '件' })
})
it('无数据、字段失效和权限异常分别展示', () => {
  expect(mapSource(chart, { data: { ...data, rows: [] } }).message).toBe('暂无数据')
  expect(mapSource(chart, { data: { ...data, fields: [] } }).message).toContain('重新映射')
  expect(mapSource(chart, { error: '无权限' }).message).toBe('无权限')
})

it('多个图表共享一次读取，按服务端间隔刷新，解绑停止计时', async () => {
  vi.useFakeTimers()
  vi.stubGlobal('window', globalThis)
  const scope = effectScope()
  try {
    const api = vi.mocked(biSourceApi.data).mockResolvedValue(data)
    const charts = ref([chart, { ...chart, id: 'b' }])
    const states = scope.run(() => useBiSeries(() => charts.value))!
    await vi.advanceTimersByTimeAsync(9999)
    expect(api).toHaveBeenCalledTimes(1)
    expect(states.get('1')?.data).toEqual(data)
    await vi.advanceTimersByTimeAsync(1)
    expect(api).toHaveBeenCalledTimes(2)
    charts.value = []
    await nextTick()
    await vi.advanceTimersByTimeAsync(30000)
    expect(api).toHaveBeenCalledTimes(2)
    expect(states.size).toBe(0)
  } finally {
    scope.stop()
    vi.unstubAllGlobals()
    vi.useRealTimers()
  }
})
