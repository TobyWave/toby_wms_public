/**
 * 浏览器配置工具
 * 用于动态设置浏览器图标和标题
 */

/**
 * 设置浏览器图标（favicon）
 * @param url 图标URL
 */
export function setFavicon(url: string): void {
  if (!url) return

  // 移除旧的 favicon link
  const oldLinks = document.querySelectorAll('link[rel="icon"], link[rel="shortcut icon"]')
  oldLinks.forEach(link => link.remove())

  // 创建新的 favicon link
  const link = document.createElement('link')
  link.rel = 'icon'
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
  if (favicon) {
    setFavicon(favicon)
  }
  if (title) {
    setPageTitle(title)
  }
}
