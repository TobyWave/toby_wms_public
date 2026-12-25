import * as icons from '@element-plus/icons-vue'
import type { ButtonConfig } from './api/menu'

type MenuButton = Partial<Pick<ButtonConfig, 'typeCode' | 'colorType' | 'buttonName' | 'buttonCode'>>
type Tone = 'primary' | 'success' | 'warning' | 'danger' | 'info' | 'default'

type IconName = keyof typeof icons
const typeIcons = new Map<string, IconName>([
  ['ButtonType_AddButton', 'Plus'],
  ['ButtonType_EditButton', 'Edit'],
  ['ButtonType_BatchEditButton', 'EditPen'],
  ['ButtonType_DeleteButton', 'Delete'],
  ['ButtonType_SoftDeleteButton', 'Delete'],
  ['ButtonType_ImportButton', 'Upload'],
  ['ButtonType_ExportButton', 'Download']
])

// 按配置原名匹配，复合动作优先，例如“取消审核”和“查看绑定历史”。
const actionIcons: [RegExp, IconName][] = [
  [/取消|撤销|回收|退回|回滚|undo/i, 'RefreshLeft'],
  [/导出|下载|export|download/i, 'Download'],
  [/导入|上传|import|upload/i, 'Upload'],
  [/查看|预览|详情|view|preview/i, 'View'],
  [/日志|历史|记录|log\b|history/i, 'Clock'],
  [/删除|清空|清除|清理|移除|作废|报废|delete|remove|clear/i, 'Delete'],
  [/新增|添加|新建|创建|\b(add|create)\b/i, 'Plus'],
  [/数量|qty|quantity/i, 'Histogram'],
  [/编辑|修改|调整|变更|更改|edit|update/i, 'Edit'],
  [/保存|应用|save/i, 'Check'],
  [/重置|初始|reset/i, 'RefreshLeft'],
  [/刷新|重试|重调|重发|补发|同步|refresh|retry/i, 'Refresh'],
  [/查询|搜索|获取|search|query/i, 'Search'],
  [/明细|列表|事务|list|detail/i, 'Tickets'],
  [/复制|克隆|copy/i, 'DocumentCopy'],
  [/打印|print/i, 'Printer'],
  [/解锁|解冻|unlock/i, 'Unlock'],
  [/锁定|冻结|lock/i, 'Lock'],
  [/禁用|停用|终止|驳回|剔除|disable|reject/i, 'CircleClose'],
  [/启用|可用|通过|完成|成功|确认|校验|enable|confirm|check/i, 'CircleCheck'],
  [/未执行|暂停|pause/i, 'VideoPause'],
  [/执行|启动|运行|恢复|\brun\b|start/i, 'VideoPlay'],
  [/审核|审批|approve/i, 'Stamp'],
  [/申请|提交|发送|下发|submit|send/i, 'Promotion'],
  [/解绑|unbind/i, 'Connection'],
  [/绑定|bind/i, 'Link'],
  [/路径|流程|route|flow/i, 'Share'],
  [/生成|generate/i, 'MagicStick'],
  [/角色|用户|role|user/i, 'User'],
  [/密码|权限|授权|password|permission/i, 'Key'],
  [/配置|设置|config|setting/i, 'Setting']
]

export function menuButtonIcon(button: MenuButton & { icon?: string }) {
  const icon = button.icon?.trim()
  // Operation 是菜单编辑器预填的通用占位图标。
  if (icon && icon !== 'Operation' && Object.prototype.hasOwnProperty.call(icons, icon)) return icon
  const standard = typeIcons.get(button.typeCode || '')
  if (standard) return standard
  const name = button.buttonName || ''
  const code = (button.buttonCode || '').replace(/_/g, ' ')
  return actionIcons.find(([pattern]) => pattern.test(name))?.[1]
    || actionIcons.find(([pattern]) => pattern.test(code))?.[1]
    || (button.typeCode === 'ButtonType_CustomDialog' ? 'FullScreen' : 'Operation')
}

const customColors = new Map([
  ['custom-purple', '#9c27b0'],
  ['custom-cyan', '#00bcd4'],
  ['custom-pink', '#e91e63'],
  ['custom-yellow', '#ffc107'],
  ['custom-deepblue', '#1a237e']
])

function actionTone(button: MenuButton): Tone {
  switch (button.typeCode) {
    case 'ButtonType_AddButton': return 'primary'
    case 'ButtonType_EditButton':
    case 'ButtonType_BatchEditButton': return 'warning'
    case 'ButtonType_DeleteButton':
    case 'ButtonType_SoftDeleteButton': return 'danger'
    case 'ButtonType_ImportButton':
    case 'ButtonType_ExportButton': return 'success'
  }

  // 通用操作与弹窗共用类型，按配置原名判断，避免切换界面语言时变色。
  const name = button.buttonName || ''
  if (/删除|作废|清空|清除|移除|解绑|撤销|取消|禁用|停用|停止|驳回|终止|强制|报废/.test(name)) return 'danger'
  if (/查看|详情|明细|预览|日志|历史/.test(name)) return 'info'
  if (/修改|编辑|调整|变更|重置|锁定|解锁|冻结|解冻|退回|重试|补发|重发|暂停/.test(name)) return 'warning'
  if (/导出|下载|保存|提交|确认|完成|通过|启用|启动|执行|绑定|审核|放行|恢复/.test(name)) return 'success'
  return 'primary'
}

export function menuButtonProps(button: MenuButton): { type?: Tone; color?: string } {
  const configured = button.colorType
  if (configured) {
    const color = customColors.get(configured)
    if (color) return { color }
    if (/^(primary|success|warning|danger|info|default)$/.test(configured)) {
      return { type: configured as Tone }
    }
  }
  return { type: actionTone(button) }
}

export function dialogRowButtonProps(button: MenuButton) {
  switch (button.typeCode) {
    case 'ButtonType_EditButton':
    case 'ButtonType_DeleteButton':
    case 'ButtonType_SoftDeleteButton':
      return { type: actionTone(button), link: true }
    default:
      return { ...menuButtonProps(button), link: !button.colorType }
  }
}

export function menuButtonColor(button: MenuButton) {
  const { type, color } = menuButtonProps(button)
  return color || (type === 'default' ? 'var(--el-text-color-regular)' : `var(--el-color-${type})`)
}

export type ToolbarLook = 'solid' | 'outline' | 'business' | 'danger' | 'custom'
export type ToolbarGroup = 'add' | 'edit' | 'business' | 'danger'

const dangerName = /删除|作废|清空|清除|移除|解绑|撤销|取消|禁用|停用|停止|驳回|终止|强制|报废/
const addName = /^(新增|添加|新建|创建)/
const editName = /^(修改|编辑|批量修改|批量编辑)$/
const solidName = /^(查询|搜索|保存|确认|确定)$/
const outlineName = /^(刷新|重置|导出|下载)$/

function customColor(button: MenuButton) {
  return button.colorType ? customColors.get(button.colorType) : undefined
}

function buttonText(button: MenuButton) {
  return (button.buttonName || button.buttonCode || '').trim()
}

export function menuToolbarLook(button: MenuButton): ToolbarLook {
  if (customColor(button)) return 'custom'
  const name = button.buttonName || ''
  switch (button.typeCode) {
    case 'ButtonType_AddButton': return 'solid'
    case 'ButtonType_EditButton':
    case 'ButtonType_BatchEditButton':
    case 'ButtonType_ExportButton': return 'outline'
    case 'ButtonType_DeleteButton':
    case 'ButtonType_SoftDeleteButton': return 'danger'
  }
  if (dangerName.test(name)) return 'danger'
  if (solidName.test(name) || addName.test(name)) return 'solid'
  if (outlineName.test(name) || /查看|详情|明细|预览|日志|历史/.test(name)) return 'outline'
  if (editName.test(name)) return 'outline'
  return 'business'
}

export function toolbarGroup(button: MenuButton): ToolbarGroup {
  if (button.typeCode === 'ButtonType_DeleteButton' || button.typeCode === 'ButtonType_SoftDeleteButton'
    || dangerName.test(button.buttonName || '')) return 'danger'
  if (button.typeCode === 'ButtonType_AddButton' || addName.test(buttonText(button))) return 'add'
  if (button.typeCode === 'ButtonType_EditButton' || button.typeCode === 'ButtonType_BatchEditButton'
    || editName.test(button.buttonName || '')) return 'edit'
  return 'business'
}

export function groupToolbarButtons<T extends MenuButton>(buttons: T[]) {
  const groups: Record<ToolbarGroup, T[]> = { add: [], edit: [], business: [], danger: [] }
  for (const button of buttons) groups[toolbarGroup(button)].push(button)
  return groups
}

export function menuToolbarButtonProps(button: MenuButton): { class: string; color?: string } {
  const look = menuToolbarLook(button)
  const color = customColor(button)
  return color ? { class: 'wms-btn wms-btn--custom', color } : { class: `wms-btn wms-btn--${look}` }
}
