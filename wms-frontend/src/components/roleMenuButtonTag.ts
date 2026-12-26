import { sysText } from '@/locales/systemText'
import type { MenuTreeNode } from '@/modules/system/api/role'

export type RoleMenuTagType = 'primary' | 'success' | 'info' | 'warning' | 'danger'

export function getRoleMenuButtonTagType(data: MenuTreeNode): RoleMenuTagType {
  if (data.type !== 3) return 'info'

  if (data.buttonType === 'dialog') {
    return data.detailTableIndex != null ? 'warning' : 'info'
  }

  const typeCode = data.typeCode || ''
  if (data.buttonType === 'detail' || data.detailTableIndex != null || /^btn_detail_\d+_.+/.test(typeCode)) {
    return 'warning'
  }

  return 'primary'
}

export function getRoleMenuButtonTagLabel(
  data: MenuTreeNode,
  siblings: MenuTreeNode[] = []
): string {
  if (data.type !== 3) return sysText('按钮')

  const detailLabel = data.detailTableLabel?.trim()

  if (data.buttonType === 'dialog') {
    if (data.detailTableIndex != null) {
      return detailLabel
        ? `${sysText('弹窗从表')} · ${detailLabel}`
        : `${sysText('弹窗从表')} ${data.detailTableIndex + 1}`
    }
    const hasDialogDetailSibling = siblings.some(
      item => item.buttonType === 'dialog' && item.detailTableIndex != null
    )
    return hasDialogDetailSibling ? sysText('弹窗主表按钮') : sysText('弹窗按钮')
  }

  const typeCode = data.typeCode || ''
  const detailButtonMatch = typeCode.match(/^btn_detail_(\d+)_.+/)
  const tableIndex = data.detailTableIndex ?? (detailButtonMatch ? Number(detailButtonMatch[1]) : undefined)
  if (data.buttonType === 'detail' || tableIndex !== undefined) {
    if (detailLabel) {
      return `${sysText('从表')} · ${detailLabel}`
    }
    return tableIndex !== undefined
      ? `${sysText('从表')} ${tableIndex + 1} ${sysText('按钮')}`
      : `${sysText('从表')}${sysText('按钮')}`
  }

  return sysText('主表按钮')
}
