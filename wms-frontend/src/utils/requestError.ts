import { isCancel, type AxiosError } from 'axios'
import { ElMessage } from 'element-plus'

interface ErrorBody {
  message?: string
  data?: unknown
}

const handled = new WeakSet<object>()

export function inlineFailure(error: Error) {
  handled.add(error)
  return error.message
}

const reasons: Record<number, string> = {
  400: '请求参数有误，请检查填写内容',
  403: '没有操作权限，请联系管理员确认授权',
  404: '请求的资源不存在，请刷新页面后重试',
  409: '数据发生冲突，请刷新后核对',
  413: '上传文件过大，请减小文件后重试',
  429: '请求过于频繁，请稍后重试',
  500: '服务器内部错误，请稍后重试，若仍失败请联系管理员',
  502: '网关无法连接服务，请稍后重试',
  503: '服务暂时不可用，请稍后重试',
  504: '网关等待服务响应超时，请稍后重试'
}

export function responseReason(status: number, body?: ErrorBody, traceId?: unknown) {
  const message = typeof body?.message === 'string' ? body.message.trim() : ''
  const generic = !message || /^(请求失败|没有权限|服务器内部错误|系统内部错误(，请联系管理员)?|Internal Server Error|Bad Request|Forbidden|Not Found)$/i.test(message)
  let reason = generic ? reasons[status] || message || '请求失败，请稍后重试' : message
  if (status === 400 && body?.data && typeof body.data === 'object') {
    const fields = Object.entries(body.data)
      .filter(([, value]) => typeof value === 'string' && value)
      .slice(0, 3).map(([key, value]) => key + '：' + value)
    if (fields.length) reason += '（' + fields.join('，') + '）'
  }
  if (status >= 500 && typeof traceId === 'string' && /^[a-f0-9]{32}$/.test(traceId)) {
    reason += '（追踪号 ' + traceId + '）'
  }
  return reason
}

// 同一请求可能由多个组件共享，或被多层 catch 处理。
export function showFailure(error: unknown, operation: string) {
  if (isCancel(error) || error === 'cancel' || error === 'close') return
  if (error && typeof error === 'object') {
    if (handled.has(error)) return
    handled.add(error)
  }
  const reason = error instanceof Error ? error.message : ''
  const message = !reason || operation.includes(reason) ? operation
    : reason.startsWith(operation) ? reason : operation + '：' + reason
  ElMessage.error({ message, showClose: true, duration: 5000 })
}

export function handleRequestFailure(error: AxiosError<ErrorBody>) {
  if (isCancel(error) || !error || typeof error !== 'object') return
  const status = error.response?.status
  if (status === 401) {
    // 登录跳转与过期会话由拦截器独立处理。
    handled.add(error)
    return
  }
  if (status && error.response) {
    error.message = responseReason(status, error.response.data, error.response.headers?.['x-trace-id']) + '（HTTP ' + status + '）'
  } else if (error.code === 'ECONNABORTED' || error.code === 'ETIMEDOUT') {
    error.message = '请求超时，请检查网络或稍后重试'
  } else if (error.request || error.code === 'ERR_NETWORK') {
    error.message = '无法连接服务器，请检查网络连接'
  } else {
    error.message = '请求配置错误，请联系管理员'
  }
  // 先让调用方补充操作名称。没有页面提示的请求在下一轮事件循环兜底。
  setTimeout(() => showFailure(error, '请求失败'), 0)
}
