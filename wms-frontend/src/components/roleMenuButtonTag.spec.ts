import { afterEach, describe, expect, it } from 'vitest'
import i18n from '@/locales'
import type { MenuTreeNode } from '@/modules/system/api/role'
import { getRoleMenuButtonTagLabel, getRoleMenuButtonTagType } from './roleMenuButtonTag'

afterEach(() => {
  i18n.global.locale.value = 'zh-CN'
})

describe('roleMenuButtonTag', () => {
  it('主从弹窗下清晰区分弹窗主表按钮与弹窗从表按钮', () => {
    const dialogMainAdd: MenuTreeNode = {
      id: '1003',
      name: '新增',
      type: 3,
      typeCode: 'ButtonType_AddButton',
      buttonType: 'dialog'
    }
    const dialogDetailAdd: MenuTreeNode = {
      id: '1004',
      name: '新增',
      type: 3,
      typeCode: 'ButtonType_AddButton',
      buttonType: 'dialog',
      detailTableIndex: 0,
      detailTableLabel: '事务明细'
    }
    const siblings = [dialogMainAdd, dialogDetailAdd]

    expect(getRoleMenuButtonTagType(dialogMainAdd)).toBe('info')
    expect(getRoleMenuButtonTagLabel(dialogMainAdd, siblings)).toBe('弹窗主表按钮')

    expect(getRoleMenuButtonTagType(dialogDetailAdd)).toBe('warning')
    expect(getRoleMenuButtonTagLabel(dialogDetailAdd, siblings)).toBe('弹窗从表 · 事务明细')
  })

  it('简单弹窗按钮与未命名从表使用简洁回退文案', () => {
    const simpleDialogBtn: MenuTreeNode = {
      id: '2001',
      name: '新增',
      type: 3,
      typeCode: 'ButtonType_AddButton',
      buttonType: 'dialog'
    }
    const unnamedDialogDetailBtn: MenuTreeNode = {
      id: '2002',
      name: '编辑',
      type: 3,
      typeCode: 'ButtonType_EditButton',
      buttonType: 'dialog',
      detailTableIndex: 0
    }

    expect(getRoleMenuButtonTagLabel(simpleDialogBtn, [simpleDialogBtn])).toBe('弹窗按钮')
    expect(getRoleMenuButtonTagLabel(unnamedDialogDetailBtn, [simpleDialogBtn, unnamedDialogDetailBtn])).toBe('弹窗从表 1')
  })

  it('菜单主表按钮与从表按钮优先展示从表名称并兼容旧编码格式', () => {
    const mainBtn: MenuTreeNode = {
      id: '3001',
      name: '新增',
      type: 3,
      typeCode: 'ButtonType_AddButton',
      buttonType: 'main'
    }
    const detailBtnWithLabel: MenuTreeNode = {
      id: '3002',
      name: '工序事务',
      type: 3,
      typeCode: 'btn_process_tx',
      buttonType: 'detail',
      detailTableIndex: 0,
      detailTableLabel: '工序'
    }
    const legacyDetailBtn: MenuTreeNode = {
      id: '3003',
      name: '删除',
      type: 3,
      typeCode: 'btn_detail_0_delete'
    }

    expect(getRoleMenuButtonTagType(mainBtn)).toBe('primary')
    expect(getRoleMenuButtonTagLabel(mainBtn)).toBe('主表按钮')

    expect(getRoleMenuButtonTagType(detailBtnWithLabel)).toBe('warning')
    expect(getRoleMenuButtonTagLabel(detailBtnWithLabel)).toBe('从表 · 工序')

    expect(getRoleMenuButtonTagType(legacyDetailBtn)).toBe('warning')
    expect(getRoleMenuButtonTagLabel(legacyDetailBtn)).toBe('从表 1 按钮')
  })
})
