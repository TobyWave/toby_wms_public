import { describe, expect, it } from 'vitest'
import { checkButtonPageOpenCondition } from './buttonPageCondition'

describe('checkButtonPageOpenCondition', () => {
  it('未配置打开条件时默认允许打开', () => {
    expect(checkButtonPageOpenCondition({}, {})).toEqual({ allowed: true })
    expect(checkButtonPageOpenCondition(undefined, null)).toEqual({ allowed: true })
  })

  it('命中允许值列表（支持字段名大小写不敏感）时允许打开', () => {
    const cfg = {
      openConditionField: 'record_type',
      openConditionValues: 'Detail',
      openConditionMessage: '只有指定类型的记录才允许打开'
    }
    expect(checkButtonPageOpenCondition(cfg, { record_type: 'Detail' })).toEqual({ allowed: true })
    expect(checkButtonPageOpenCondition(cfg, { RECORD_TYPE: ' Detail ' })).toEqual({ allowed: true })
  })

  it('未命中允许值或父行缺少字段时阻止打开并返回提示', () => {
    const cfg = {
      openConditionField: 'record_type',
      openConditionValues: 'Detail',
      openConditionMessage: '只有指定类型的记录才允许打开'
    }
    expect(checkButtonPageOpenCondition(cfg, { record_type: 'Draft' })).toEqual({
      allowed: false,
      message: '只有指定类型的记录才允许打开'
    })
    expect(checkButtonPageOpenCondition(cfg, {})).toEqual({
      allowed: false,
      message: '只有指定类型的记录才允许打开'
    })
  })

  it('支持逗号分隔多个允许值以及默认提示文案', () => {
    const cfg = {
      openConditionField: 'status',
      openConditionValues: 'Active, Pending'
    }
    expect(checkButtonPageOpenCondition(cfg, { status: 'Pending' })).toEqual({ allowed: true })
    expect(checkButtonPageOpenCondition(cfg, { status: 'Closed' })).toEqual({
      allowed: false,
      message: '当前数据不满足打开条件'
    })
  })
})
