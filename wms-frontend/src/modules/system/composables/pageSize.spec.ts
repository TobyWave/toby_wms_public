import { describe, expect, it } from 'vitest'
import { DEFAULT_PAGE_SIZE, PAGE_SIZES } from './pageSize'

describe('菜单页分页', () => {
  it('默认每页 50 条，并提供约定的可选条数', () => {
    expect(DEFAULT_PAGE_SIZE).toBe(50)
    expect(PAGE_SIZES).toEqual([10, 20, 50, 100, 500, 1000])
    expect(PAGE_SIZES).toContain(DEFAULT_PAGE_SIZE)
  })
})
