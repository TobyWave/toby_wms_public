const menuNames: Record<string, string> = {}
const terms: Record<string, string> = { 用户: 'user', 角色: 'role', 系统: 'system', 菜单: 'menu', 配置: 'config', 查询: 'query', 列表: 'list', 字典: 'dict' }

const phrases = Object.keys(terms).sort((a, b) => b.length - a.length)

function englishCode(name: string) {
  const text = name.trim().toLowerCase()
  if (Object.hasOwnProperty.call(menuNames, text)) return menuNames[text]
  let rest = text.replace(/管理$/, '')
  const parts: string[] = []
  while (rest) {
    const token = rest.match(/^[a-z0-9]+|^[\s_-]+/)?.[0]
    if (token) {
      if (/^[a-z0-9]/.test(token)) parts.push(token)
      rest = rest.slice(token.length)
      continue
    }
    const phrase = phrases.find(word => rest.startsWith(word))
    // 无法完整翻译时让设计者填写，避免漏掉业务含义。
    if (!phrase) return ''
    parts.push(terms[phrase])
    rest = rest.slice(phrase.length)
  }
  return parts.join('-')
}

export function suggestedMenuCode(name: string, used: Set<string>) {
  const slug = englishCode(name)
  if (!slug) return ''
  const base = (/^[a-z]/.test(slug) ? slug : 'menu-' + slug).slice(0, 58).replace(/-$/, '')
  let code = base
  for (let n = 2; used.has(code); n++) code = base + '-' + n
  return code
}
