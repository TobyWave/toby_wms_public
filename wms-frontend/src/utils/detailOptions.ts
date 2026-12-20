/** 数字 ID 需保留 DIC: 前缀，字典编码直接传给编码接口。 */
export function dictionaryKey(source: string) {
  const key = source.trim().replace(/^DIC:/i, '').trim()
  return /^\d+$/.test(key) ? 'DIC:' + key : key
}

export function detailActionRows<T>(rows: T[], checked: T[], current: T | null): T[] {
  if (checked.length) {
    const visible = new Set(rows)
    return checked.filter(row => visible.has(row))
  }
  return current != null && rows.includes(current) ? [current] : []
}
