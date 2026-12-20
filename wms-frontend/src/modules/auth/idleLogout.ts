export const IDLE_MINUTES = 'system.login.idle_minutes'
export const LAST_ACTIVITY = 'wms.lastActivity'

export function idleMinutes(value?: string) {
  const minutes = Number(value)
  return Number.isInteger(minutes) && minutes >= 1 && minutes <= 1440 ? minutes : 10
}

// 所有标签页共用最后操作时间。定时器只负责唤醒检查，休眠期间仍按实际时间计时。
export function monitorIdle(token: string, minutes: number, expire: () => void) {
  const timeout = minutes * 60_000
  const inputs = ['pointerdown', 'keydown', 'wheel', 'input', 'click']
  let timer: ReturnType<typeof setTimeout>
  let stopped = false

  function check(event?: Event) {
    if (stopped) return
    const now = Date.now()
    const current = localStorage.getItem('token')
    if (current !== token) {
      stop()
      // 其他标签页已切换账号，不能清除新会话。
      if (current) window.location.reload()
      else expire()
      return
    }

    let last = Number(localStorage.getItem(LAST_ACTIVITY))
    if (last > 0 && now - last >= timeout) {
      event?.stopImmediatePropagation()
      stop()
      expire()
      return
    }
    if (!Number.isSafeInteger(last) || last <= 0 || last > now || (event?.isTrusted && inputs.includes(event.type))) {
      last = now
      localStorage.setItem(LAST_ACTIVITY, String(now))
    }
    clearTimeout(timer)
    timer = setTimeout(check, last + timeout - now)
  }

  function onStorage(event: StorageEvent) {
    if (!event.key || event.key === 'token' || event.key === LAST_ACTIVITY) check()
  }

  function stop() {
    stopped = true
    clearTimeout(timer)
    for (const type of inputs) window.removeEventListener(type, check, true)
    window.removeEventListener('storage', onStorage)
    window.removeEventListener('pageshow', check)
    window.removeEventListener('focus', check)
    document.removeEventListener('visibilitychange', check)
  }

  for (const type of inputs) window.addEventListener(type, check, { capture: true, passive: true })
  window.addEventListener('storage', onStorage)
  window.addEventListener('pageshow', check)
  window.addEventListener('focus', check)
  document.addEventListener('visibilitychange', check)
  check()
  return stop
}
