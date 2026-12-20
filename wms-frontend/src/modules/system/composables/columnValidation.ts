import { sysText } from '@/locales/systemText'
import type { ColumnConfig } from '../api/menu'

export function validateColumn(col: ColumnConfig, value: unknown) {
  const text = String(value ?? '')
  const configured = col.validationRules
  const rules = [...(col.rules || [])]
  if (Array.isArray(configured)) rules.push(...configured)
  else if (configured) {
    for (const [type, limit] of Object.entries(configured)) {
      if (type.endsWith('Message') || limit == null || limit === false || limit === '') continue
      rules.push({ type, value: String(limit), message: String(configured[type + 'Message'] || '') })
    }
  }
  for (const rule of rules) {
    const empty = !text.trim()
    if (empty && rule.type !== 'required') continue
    const limit = Number(rule.value)
    let valid = true
    switch (rule.type) {
      case 'required': valid = !empty; break
      case 'email': valid = /^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(text); break
      case 'phone': valid = /^1[3-9]\d{9}$/.test(text); break
      case 'number': valid = Number.isFinite(Number(text)); break
      case 'min': case 'minValue': valid = Number.isFinite(Number(text)) && Number(text) >= limit; break
      case 'max': case 'maxValue': valid = Number.isFinite(Number(text)) && Number(text) <= limit; break
      case 'minLength': valid = text.length >= limit; break
      case 'maxLength': valid = text.length <= limit; break
      case 'exactLength': valid = text.length === limit; break
      case 'pattern':
        try { valid = new RegExp(rule.value || '').test(text) }
        catch { throw new Error(sysText('{0}的正则配置有误', col.columnName || col.field)) }
    }
    if (!valid) throw new Error(rule.message || sysText(
      empty ? '{0}不能为空' : '{0}未通过校验（{1}）',
      col.columnName || col.field,
      (rule.type + ' ' + (rule.value ?? '')).trim()))
  }
}
