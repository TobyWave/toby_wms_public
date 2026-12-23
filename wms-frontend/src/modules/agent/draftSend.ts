export type DraftMode = 'sql' | 'plan'

export interface SendScope {
  mode: DraftMode
  prompt: string
  includeSql: boolean
  sql: string
  table: string
  fields: string[]
}

export function describeSend(scope: SendScope) {
  const items = ['需求说明']
  if (scope.mode === 'plan' && scope.table.trim()) {
    items.push('表名 ' + scope.table.trim())
    if (scope.fields.length) items.push('授权字段字典（' + scope.fields.length + ' 个）')
  }
  if (scope.includeSql && scope.sql.trim()) items.push('当前 SQL')
  return items
}

export function buildPlanContext(scope: Pick<SendScope, 'includeSql' | 'sql' | 'table' | 'fields'>) {
  // 后端根据选中的表追加受控字段，不重复发送客户端字典。
  return scope.includeSql && scope.sql.trim() ? '当前 SQL：\n' + scope.sql.trim() : ''
}
