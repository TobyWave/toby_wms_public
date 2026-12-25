import type { ButtonPageConfig } from '../types/menuConfig'

export interface OpenConditionCheckResult {
  allowed: boolean
  message?: string
}

function readFieldCaseInsensitive(row: Record<string, any> | null | undefined, field: string): unknown {
  if (!row || !field) return undefined
  if (field in row) return row[field]
  const lower = field.toLowerCase()
  const matched = Object.keys(row).find(key => key.toLowerCase() === lower)
  return matched ? row[matched] : undefined
}

/**
 * 校验按钮弹窗的打开前置条件。
 * 未配置 openConditionField 时默认放行；配置了 openConditionValues 时要求父行字段值命中允许值列表（英文逗号分隔）。
 */
export function checkButtonPageOpenCondition(
  pageConfig: Pick<ButtonPageConfig, 'openConditionField' | 'openConditionValues' | 'openConditionMessage'> | null | undefined,
  parentRow: Record<string, any> | null | undefined
): OpenConditionCheckResult {
  const field = pageConfig?.openConditionField?.trim()
  if (!field) {
    return { allowed: true }
  }
  const rawAllowed = pageConfig?.openConditionValues?.trim() ?? ''
  const allowedValues = rawAllowed
    .split(',')
    .map(item => item.trim())
    .filter(item => item.length > 0)

  const actualValue = readFieldCaseInsensitive(parentRow, field)
  const actualText = actualValue === null || actualValue === undefined ? '' : String(actualValue).trim()

  const passed = allowedValues.length > 0
    ? allowedValues.includes(actualText)
    : actualText.length > 0

  if (passed) {
    return { allowed: true }
  }
  const message = pageConfig?.openConditionMessage?.trim() || '当前数据不满足打开条件'
  return { allowed: false, message }
}
