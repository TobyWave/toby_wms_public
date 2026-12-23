import { describe, expect, it } from 'vitest'
import { buildPlanContext, describeSend } from './draftSend'

describe('配置助手发送范围', () => {
  it('默认只发送需求和可选表字段，不附带原 SQL', () => {
    const items = describeSend({
      mode: 'sql', prompt: '按类别分组', includeSql: false, sql: 'SELECT secret FROM demo_items',
      table: '', fields: []
    })
    expect(items).toEqual(['需求说明'])
    expect(items.join()).not.toContain('SELECT')
  })

  it('勾选后才把当前 SQL 列入发送清单', () => {
    expect(describeSend({
      mode: 'sql', prompt: '改查询', includeSql: true, sql: 'SELECT id FROM demo_items',
      table: '', fields: []
    })).toEqual(['需求说明', '当前 SQL'])
  })

  it('结构化模式列出表名和授权字段字典，表可留空', () => {
    expect(describeSend({
      mode: 'plan', prompt: '超期汇总', includeSql: false, sql: 'SELECT 1',
      table: 'demo_items', fields: ['zone', 'duration']
    })).toEqual(['需求说明', '表名 demo_items', '授权字段字典（2 个）'])
    expect(describeSend({
      mode: 'plan', prompt: '超期汇总', includeSql: true, sql: 'SELECT 1',
      table: '', fields: []
    })).toEqual(['需求说明', '当前 SQL'])
  })

  it('字典由后端追加，客户端只拼接勾选的 SQL', () => {
    expect(buildPlanContext({
      includeSql: false, sql: 'SELECT secret FROM demo_items', table: 'demo_items', fields: ['zone', 'duration']
    })).toBe('')
    expect(buildPlanContext({
      includeSql: true, sql: 'SELECT id FROM demo_items', table: '', fields: []
    })).toBe('当前 SQL：\nSELECT id FROM demo_items')
    expect(buildPlanContext({
      includeSql: false, sql: 'SELECT secret FROM demo_items', table: '', fields: []
    })).toBe('')
  })
})
