import { describe, expect, it } from 'vitest'
import { HELP_FAQ_MAX } from './articleFaq'
import { HELP_IMAGE_MAX } from './articleImages'
import {
  HELP_PACK_MAX_ITEMS,
  buildHelpPack,
  collectExportItems,
  exportableCatalog,
  helpPackHasForbiddenFields,
  matchHelpPack,
  normalizeCatalog,
  parseHelpPack,
  parseHelpPackText,
  runHelpImport,
  selectedImportRows,
  serializeHelpPack,
  shouldEmitHelpChanged,
  toExportItem,
  toImportPayload,
  type HelpCatalogRow,
  type HelpPackItem
} from './transfer'
import { transferText } from './transferText'

const PNG_1X1 = 'data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mP8z8BQDwAEhQGAhKmMIQAAAABJRU5ErkJggg=='

function sampleDoc(extra: Record<string, unknown> = {}) {
  return {
    intro: '按部门查询',
    steps: '输入编码后查询',
    cautions: '核对组织',
    auto: true,
    faq: [{ question: '查不到怎么办', answer: '重置条件后重试', exception: false }],
    images: [{ caption: '查询区', dataUrl: PNG_1X1 }],
    ...extra
  }
}

function sampleItem(extra: Partial<HelpPackItem> = {}): HelpPackItem {
  return {
    menuCode: 'department-list',
    name: '部门查询',
    locale: 'zh-CN',
    doc: sampleDoc(),
    ...extra
  }
}

const catalog: HelpCatalogRow[] = [
  { menuId: '11', menuCode: 'department-list', name: '部门查询', locale: 'zh-CN', version: 0, exists: true },
  { menuId: '11', menuCode: 'department-list', name: '部门查询', locale: 'en-US', version: 2, exists: false },
  { menuId: '12', menuCode: 'new-entry', name: '录入', locale: 'zh-CN', version: 1, exists: true }
]

describe('帮助说明导出包', () => {
  it('只保留编码、名称、语言和正文白名单，去掉源 ID、版本和用户信息', () => {
    const item = toExportItem({ ...catalog[0], version: 9 }, {
      ...sampleDoc({
        locale: 'zh-CN',
        version: 9,
        menuId: '11',
        username: 'admin'
      }),
      locale: 'zh-CN',
      version: 9
    })
    expect(item).toEqual(sampleItem())
    const json = serializeHelpPack(buildHelpPack([item!]))
    expect(helpPackHasForbiddenFields(JSON.parse(json))).toBe(false)
    expect(json).not.toContain('menuId')
    expect(json).not.toContain('version')
    expect(json).not.toContain('admin')
  })

  it('读取结果语言不一致时拒绝写入导出项，目录只列出已有说明', () => {
    expect(toExportItem(catalog[0], { ...sampleDoc(), locale: 'en-US' })).toBeNull()
    expect(toExportItem(catalog[0], { ...sampleDoc(), locale: 'zh-CN', version: 1 })).toBeNull()
    expect(exportableCatalog(catalog).map(row => row.locale + row.menuCode)).toEqual([
      'zh-CNdepartment-list',
      'zh-CNnew-entry'
    ])
  })

  it('逐条读取已选项，失败项不进入导出包', async () => {
    const result = await collectExportItems(
      [catalog[0], catalog[2]],
      async (menuId, locale) => {
        if (menuId === '12') throw new Error('timeout')
        return { ...sampleDoc(), locale }
      }
    )
    expect(result.items).toHaveLength(1)
    expect(result.items[0].menuCode).toBe('department-list')
    expect(result.failed).toEqual([{ menuCode: 'new-entry', locale: 'zh-CN', reason: 'timeout' }])
  })
})

describe('帮助说明导入校验', () => {
  it('拒绝无效 JSON、错误结构和超量条目', () => {
    expect(parseHelpPackText('{')).toEqual({ ok: false, issues: [{ code: 'json' }] })
    expect(parseHelpPack([])).toEqual({ ok: false, issues: [{ code: 'structure' }] })
    expect(parseHelpPack({ items: [] })).toEqual({ ok: false, issues: [{ code: 'empty' }] })
    const tooMany = Array.from({ length: HELP_PACK_MAX_ITEMS + 1 }, (_, index) =>
      sampleItem({ menuCode: 'menu-' + index })
    )
    expect(parseHelpPack({ items: tooMany }).ok).toBe(false)
  })

  it('拒绝重复编码语言、非法语言、超长正文、超量问答和坏图', () => {
    expect(parseHelpPack({ items: [sampleItem(), sampleItem()] }).ok).toBe(false)
    expect(parseHelpPack({ items: [sampleItem({ locale: 'fr-FR' as HelpPackItem['locale'] })] }).ok).toBe(false)
    expect(parseHelpPack({
      items: [sampleItem({ doc: sampleDoc({ intro: '字'.repeat(1001) }) })]
    }).ok).toBe(false)
    expect(parseHelpPack({
      items: [sampleItem({
        doc: sampleDoc({
          faq: Array.from({ length: HELP_FAQ_MAX + 1 }, (_, index) => ({
            question: 'Q' + index,
            answer: 'A' + index,
            exception: false
          }))
        })
      })]
    }).ok).toBe(false)
    expect(parseHelpPack({
      items: [sampleItem({
        doc: sampleDoc({
          images: Array.from({ length: HELP_IMAGE_MAX + 1 }, () => ({ caption: '图', dataUrl: PNG_1X1 }))
        })
      })]
    }).ok).toBe(false)
    expect(parseHelpPack({
      items: [sampleItem({
        doc: sampleDoc({ images: [{ caption: '坏图', dataUrl: 'javascript:alert(1)' }] })
      })]
    }).ok).toBe(false)
  })

  it('通过校验后仍只保留白名单字段', () => {
    const parsed = parseHelpPack({
      items: [{
        ...sampleItem(),
        menuId: '99',
        version: 8,
        username: 'alice',
        doc: sampleDoc({ version: 8, menuId: '99' })
      }]
    })
    expect(parsed.ok).toBe(true)
    if (!parsed.ok) return
    expect(helpPackHasForbiddenFields(parsed.pack)).toBe(false)
    expect(parsed.pack.items[0]).toEqual(sampleItem())
  })
})

describe('帮助说明导入匹配', () => {
  it('按编码和语言标出新增、冲突和缺失，version=0 且已有文档视为冲突', () => {
    const pack = parseHelpPack({
      items: [
        sampleItem(),
        sampleItem({ locale: 'en-US', name: 'Location query' }),
        sampleItem({ menuCode: 'missing-menu', name: '不存在' })
      ]
    })
    expect(pack.ok).toBe(true)
    if (!pack.ok) return
    const rows = matchHelpPack(pack.pack, catalog)
    expect(rows.map(row => row.status)).toEqual(['conflict', 'new', 'missing'])
    expect(rows[0].version).toBe(0)
    expect(rows[0].selected).toBe(false)
    expect(rows[1].selected).toBe(true)
    expect(rows[1].menuId).toBe('11')
    expect(rows[2].selected).toBe(false)
    expect(selectedImportRows(rows).map(row => row.locale)).toEqual(['en-US'])
  })

  it('导入载荷使用预览时的目标版本，冲突项才覆盖', () => {
    const rows = matchHelpPack({
      items: [sampleItem(), sampleItem({ locale: 'en-US' })]
    }, catalog)
    rows[0].selected = true
    expect(toImportPayload(rows[0])).toMatchObject({
      menuId: '11',
      menuCode: 'department-list',
      locale: 'zh-CN',
      version: 0,
      overwrite: true
    })
    expect(toImportPayload(rows[1])).toMatchObject({
      menuId: '11',
      locale: 'en-US',
      version: 2,
      overwrite: false
    })
    expect(toImportPayload(rows[0])).not.toHaveProperty('name')
  })
})

describe('帮助说明逐条导入', () => {
  it('按条提交并记录失败，成功或部分成功才需要通知变更', async () => {
    const rows = matchHelpPack({
      items: [sampleItem({ locale: 'en-US' }), sampleItem({ menuCode: 'new-entry', name: '录入' })]
    }, catalog)
    rows[1].selected = true
    const posted: unknown[] = []
    const result = await runHelpImport(rows, async payload => {
      posted.push(payload)
      if (payload.menuCode === 'new-entry') throw new Error('conflict')
    })
    expect(posted).toHaveLength(2)
    expect(result.succeeded).toBe(1)
    expect(result.failed).toEqual([{ menuCode: 'new-entry', locale: 'zh-CN', reason: 'conflict' }])
    expect(shouldEmitHelpChanged(result.succeeded)).toBe(true)
    expect(shouldEmitHelpChanged(0)).toBe(false)
  })
})

describe('帮助说明目录与文案', () => {
  it('规范化目录行，忽略无效语言', () => {
    expect(normalizeCatalog([
      { menuId: 11, menuCode: 'department-list', name: '部门查询', locale: 'zh-CN', version: 0, exists: true },
      { menuId: '11', menuCode: 'department-list', name: '部门查询', locale: 'fr-FR', version: 1, exists: true }
    ])).toEqual([catalog[0]])
  })

  it('按中英泰返回导入导出文案', () => {
    expect(transferText('zh-CN').entry).toBe('导入导出说明')
    expect(transferText('en-US').conflict).toBe('Conflict')
    expect(transferText('th-TH').created).toBe('ใหม่')
  })
})
