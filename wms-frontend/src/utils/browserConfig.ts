import DEFAULT_ICON from '@/assets/toby.svg?url'

export { DEFAULT_ICON }
export { default as DEFAULT_LOGO } from '@/assets/toby.svg?url'

export function clearFavicon(): void {
  const oldLinks = document.querySelectorAll('link[rel="icon"], link[rel="shortcut icon"]')
  oldLinks.forEach(link => link.remove())
}

export function setFavicon(url: string): void {
  clearFavicon()
  if (!url) return

  const link = document.createElement('link')
  link.rel = 'icon'
  if (url !== DEFAULT_ICON) link.onerror = () => {
    if (link.isConnected) setFavicon(DEFAULT_ICON)
  }
  link.href = url
  document.head.appendChild(link)
}

/**
 * 设置浏览器标题
 * @param title 标题文本
 */
export function setPageTitle(title: string): void {
  if (!title) return
  document.title = title
}

/**
 * 同时设置浏览器图标和标题
 * @param favicon 图标URL
 * @param title 标题文本
 */
export function setBrowserConfig(favicon?: string, title?: string): void {
  setFavicon(favicon || DEFAULT_ICON)
  if (title) {
    setPageTitle(title)
  }
}
