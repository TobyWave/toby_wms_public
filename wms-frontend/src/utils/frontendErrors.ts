import type { App } from 'vue'

const handledApiErrors = new WeakSet<Error>()

export function apiFailure(message: string) {
  const error = new Error(message)
  handledApiErrors.add(error)
  return error
}

type Source = 'vue' | 'runtime' | 'promise' | 'resource'

function classify(message: string) {
  if (/cannot (read|set)|null is not|undefined is not an object/i.test(message)) return 'null-access'
  if (/not a function/i.test(message)) return 'not-function'
  if (/is not defined/i.test(message)) return 'undefined-variable'
  if (/call stack|recursion/i.test(message)) return 'stack-overflow'
  if (/dynamically imported|loading chunk|module script/i.test(message)) return 'chunk-load'
  if (/unexpected token|JSON.parse/i.test(message)) return 'parse'
  return 'unknown'
}

// 只提取本站代码文件名和位置，丢弃异常原文、函数实参、URL 查询串。
function frame(url: string, line?: number, column?: number) {
  try {
    const file = new URL(url, location.href)
    if (file.origin !== location.origin || !/^\/(assets|src)\//.test(file.pathname)) return ''
    const name = file.pathname.split('/').pop() || ''
    if (!/^[\w.-]{1,120}\.(js|css|ts|vue)$/.test(name)) return ''
    return line ? name + ':' + line + ':' + (column || 0) : name
  } catch {
    return ''
  }
}

function stackFrames(error: Error) {
  const frames: string[] = []
  for (const line of (error.stack || '').slice(0, 8192).split('\n')) {
    const match = line.match(/(https?:\/\/[^\s()]+):(\d{1,9}):(\d{1,9})\)?$/)
    if (!match) continue
    const value = frame(match[1], Number(match[2]), Number(match[3]))
    if (value) frames.push(value)
    if (frames.length === 12) break
  }
  return frames
}

export function installFrontendErrors(app: App, token: () => string, path: () => string) {
  if (import.meta.env.VITE_FRONTEND_ERRORS === 'false') return
  const seen = new Map<string, number>()
  const sent: number[] = []

  function capture(source: Source, value: unknown, component = 'unknown', fallback = '') {
    try {
      const auth = token()
      if (!auth || value === 'cancel' || value === 'close') return
      if (value && typeof value === 'object' && ('isAxiosError' in value || '__CANCEL__' in value)) return
      const error = value instanceof Error ? value : new Error()
      if (handledApiErrors.has(error) || /^(AbortError|CanceledError)$/.test(error.name)) return
      const frames = value instanceof Error ? stackFrames(error) : []
      if (!frames.length && fallback) frames.push(fallback)
      const page = path()
      const browser = navigator.userAgent.match(/(?:Edg|Firefox)\/\d+/)?.[0]
        || navigator.userAgent.match(/Chrome\/\d+/)?.[0]
        || navigator.userAgent.match(/Version\/(\d+).*Safari/)?.[1]?.replace(/^/, 'Safari/') || 'unknown'
      const report = {
        source, frames, browser,
        type: source === 'resource' ? 'ResourceError' : /^(Type|Range|Reference|Syntax|URI)Error$/.test(error.name) ? error.name : 'Error',
        reason: source === 'resource' ? 'resource' : classify(error.message),
        page: /^\/(?:[\w-]{1,80}(?:\/[\w-]{1,80})?)?$/.test(page) ? page : '/',
        component: /^[\w$-]{1,80}$/.test(component) ? component : 'unknown',
        build: import.meta.env.VITE_BUILD_ID || 'dev'
      }
      const key = [source, report.type, report.reason, report.page, report.component, frames[0]].join('|')
      const now = Date.now()
      for (const [id, time] of seen) if (now - time >= 300000) seen.delete(id)
      while (sent.length && now - sent[0] >= 60000) sent.shift()
      if (seen.has(key) || sent.length >= 10) return
      seen.set(key, now)
      sent.push(now)
      // 独立于业务请求拦截器，避免触发登录跳转、错误提示和递归上报。
      void fetch('/api/log/frontend-error', {
        method: 'POST', redirect: 'error', credentials: 'omit',
        headers: { 'Content-Type': 'application/json', Authorization: 'Bearer ' + auth },
        body: JSON.stringify(report)
      }).catch(() => {})
    } catch {
      // 采集失败不影响页面运行。
    }
  }

  const previous = app.config.errorHandler
  app.config.errorHandler = (error, instance, info) => {
    const options = instance?.$options as { name?: string, __name?: string } | undefined
    capture('vue', error, options?.name || options?.__name)
    if (previous) previous(error, instance, info)
    else console.error(error)
  }
  window.addEventListener('error', (event: Event) => {
    if (event instanceof ErrorEvent) {
      capture('runtime', event.error, 'unknown', frame(event.filename, event.lineno, event.colno))
    } else {
      const target = event.target
      const asset = target instanceof HTMLScriptElement ? target.src : target instanceof HTMLLinkElement ? target.href : ''
      const file = asset && frame(asset)
      if (file) capture('resource', null, 'unknown', file)
    }
  }, true)
  window.addEventListener('unhandledrejection', event => capture('promise', event.reason))
}
