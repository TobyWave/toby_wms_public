export const MAX_BATCH_ITEMS = 500
export const BATCH_PREFIX = 'BATCH:'

const TOKEN_SPLIT = /[\r\n,，;；\t]+/

export function parseBatchTokens(raw: string): { items: string[]; truncated: boolean } {
  const items: string[] = []
  const seen = new Set<string>()
  for (const part of String(raw ?? '').split(TOKEN_SPLIT)) {
    const token = part.trim()
    if (!token || seen.has(token)) continue
    seen.add(token)
    items.push(token)
  }
  if (items.length > MAX_BATCH_ITEMS) {
    return { items: items.slice(0, MAX_BATCH_ITEMS), truncated: true }
  }
  return { items, truncated: false }
}

export function isBatchTextValue(value: unknown): boolean {
  return typeof value === 'string' && (value.includes('\n') || value.startsWith(BATCH_PREFIX))
}

export function formatBatchPreview(raw: string): { count: number; items: string[] } {
  const source = raw.startsWith(BATCH_PREFIX) ? raw.slice(BATCH_PREFIX.length) : raw
  const { items } = parseBatchTokens(source)
  return { count: items.length, items }
}

export function storeBatchValue(items: string[]): string {
  if (items.length >= 2) return items.join('\n')
  return items[0] ?? ''
}
