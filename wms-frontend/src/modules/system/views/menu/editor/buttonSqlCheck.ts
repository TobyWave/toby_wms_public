import type { ButtonConfig, ColumnConfig } from '../../../types/menuConfig'

export interface SqlContext {
  button: ButtonConfig
  columns: ColumnConfig[]
  mappings?: { targetField?: string; targetParam?: string }[]
  single?: boolean
}

function parameterSources({ button, columns, mappings }: SqlContext) {
  const names = new Set(['_currentUsername', '_currentIp'])
  const add = button.typeCode === 'ButtonType_AddButton'
  const operation = button.typeCode === 'ButtonType_OperationButton'
  if (add) names.add(columns.find(c => c.isPrimaryKey)?.field || 'id')
  if (!add && (!operation || button.selectionMode !== 'none')) {
    columns.forEach(c => names.add(c.field))
  }
  if (button.typeCode !== 'ButtonType_DeleteButton' && (!operation || button.showForm)) {
    try {
      const fields = typeof button.formFields === 'string' ? JSON.parse(button.formFields || '[]') : button.formFields
      if (Array.isArray(fields)) fields.forEach(f => names.add(f?.field))
    } catch { /* 无法读取的字段不作为已知来源 */ }
  }
  for (const m of Array.isArray(mappings) ? mappings : []) {
    const target = m.targetField || m.targetParam
    if (target) names.add(target)
  }
  return names
}

// 仅用于编辑提示。跳过文本、标识符和注释，避免将字符串内的分号或关键字当作 SQL。
function scan(sql: string) {
  let code = ''
  let unclosed = false
  let quotedParam = false
  for (let i = 0; i < sql.length; i++) {
    const c = sql[i]
    if (sql.startsWith('/*', i)) {
      const end = sql.indexOf('*/', i + 2)
      if (end < 0) { unclosed = true; break }
      i = end + 1
      code += ' '
    } else if ((sql.startsWith('--', i) && /\s/.test(sql[i + 2])) || (c === '#' && sql[i + 1] !== '{')) {
      const end = sql.indexOf('\n', i)
      if (end < 0) break
      i = end
      code += ' '
    } else if (c === "'" || c === '"' || c === '\x60') {
      const start = i
      while (++i < sql.length) {
        if (sql[i] === '\\') i++
        else if (sql[i] === c && sql[i + 1] === c) i++
        else if (sql[i] === c) break
      }
      if (i >= sql.length) unclosed = true
      if (/[#$]\{/.test(sql.slice(start, i))) quotedParam = true
      code += ' ? '
    } else {
      code += c
    }
  }
  return { statements: code.split(';').map(s => s.trim()).filter(Boolean), unclosed, quotedParam }
}

export function checkButtonSql(sql: string, context: SqlContext, t: (key: string, ...args: unknown[]) => string) {
  const { statements, unclosed, quotedParam } = scan(sql)
  const errors: string[] = []
  const warnings: string[] = []
  const sources = parameterSources(context)
  const params = new Set<string>()
  const types: string[] = []
  const limit = context.single ? 1 : 10
  if (!statements.length) errors.push(t('请输入至少一条SQL语句'))
  if (statements.length > limit) errors.push(t('当前有 {0} 条 SQL，此处最多允许 {1} 条。', statements.length, limit))
  if (unclosed) errors.push(t('引号或块注释未闭合。'))
  if (quotedParam) errors.push(t('参数占位符不能放在引号内，请直接写 #{field}。'))
  statements.forEach((statement, i) => {
    const type = statement.match(/^\w+/)?.[0].toUpperCase() || '?'
    types.push(type)
    const code = statement.replace(/#\{([A-Za-z_]\w*)\}/g, (_, name) => {
      params.add(name)
      return '?'
    }).replace(/\$\{ids\}/gi, () => {
      params.add('${ids}')
      return '?'
    })
    if (/[#$]\{/.test(code)) errors.push(t('第 {0} 条占位符错误，请用 #{field} 或 IN (${ids})。', i + 1))
    const blocked = code.match(/\b(DROP|TRUNCATE|ALTER|CREATE|GRANT|REVOKE|EXECUTE|EXEC|CALL)\b/i)
    if (blocked) errors.push(t('第{0}条: 包含危险关键字"{1}",已拒绝执行', i + 1, blocked[0]))
    else if (!['SELECT', 'INSERT', 'UPDATE', 'DELETE'].includes(type)) {
      errors.push(t('第{0}条: 不支持的SQL类型"{1}",只支持SELECT/INSERT/UPDATE/DELETE', i + 1, type))
    } else if (type === 'SELECT' && context.button.typeCode !== 'ButtonType_OperationButton') {
      errors.push(t('第 {0} 条为 SELECT，写入按钮请使用 INSERT、UPDATE 或 DELETE。', i + 1))
    }
    if (['UPDATE', 'DELETE'].includes(type) && !/\bWHERE\b/i.test(code)) {
      warnings.push(t('第 {0} 条缺少 WHERE，请确认是否要操作全表。', i + 1))
    }
  })
  const missing = [...params].filter(p => p.startsWith('$')
    ? context.button.typeCode === 'ButtonType_AddButton' || (context.button.typeCode === 'ButtonType_OperationButton' && context.button.selectionMode === 'none')
    : !sources.has(p))
  if (missing.length) warnings.push(t('未确认参数来源：{0}。请核对表单字段、选中行、主键或字段映射。', missing.join(', ')))
  const type = errors.length ? 'error' : warnings.length ? 'warning' : 'success'
  const title = errors.length ? t('SQL 基础检查未通过') : warnings.length ? t('请核对 SQL 配置') : t('SQL 基础检查通过')
  return { type, title, errors, warnings, params: [...params], types } as const
}
