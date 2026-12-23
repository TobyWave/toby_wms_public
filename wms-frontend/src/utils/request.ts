import { apiFailure } from './frontendErrors'
import { handleRequestFailure, responseReason } from './requestError'
import axios, { type AxiosInstance, type AxiosRequestConfig, type InternalAxiosRequestConfig } from 'axios'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/store/modules/user'
import { toValue } from 'vue'

declare module 'axios' {
  interface AxiosRequestConfig {
    authGeneration?: number
    authToken?: string
  }
  interface InternalAxiosRequestConfig {
    authGeneration?: number
    authToken?: string
  }
}

// 开发环境和生产环境都使用相对路径，由 Nginx 代理转发
const baseURL = '/api'

// 防止401重复处理
let isHandling401 = false

// 创建带类型的 axios 实例
const service = axios.create({
  baseURL,
  timeout: 10000
}) as AxiosInstance & {
  <T = any>(config: AxiosRequestConfig): Promise<T>
  get<T = any>(url: string, config?: AxiosRequestConfig): Promise<T>
  post<T = any>(url: string, data?: any, config?: AxiosRequestConfig): Promise<T>
  put<T = any>(url: string, data?: any, config?: AxiosRequestConfig): Promise<T>
  delete<T = any>(url: string, config?: AxiosRequestConfig): Promise<T>
}

export function resetAuthRedirectForTests() {
  isHandling401 = false
}

service.interceptors.request.use(
  config => {
    const userStore = useUserStore()
    const token = String(toValue(userStore.token) || '')
    const generation = Number(toValue(userStore.authGeneration) || 0)
    config.authToken = token
    config.authGeneration = generation
    if (token) {
      config.headers.Authorization = `Bearer ${token}`
    }
    return config
  },
  error => {
    return Promise.reject(error)
  }
)

service.interceptors.response.use(
  response => {
    // 如果是 blob 类型（文件下载），直接返回整个 response
    if (response.config.responseType === 'blob') {
      return response.data
    }

    const { code, message, data } = response.data

    if (code === 200) {
      return data
    } else {
      return Promise.reject(apiFailure(responseReason(code, { message, data }, response.headers?.['x-trace-id'])))
    }
  },
  error => {
    handleRequestFailure(error)
    if (error.response?.status === 401) {
      const sent = error.config as InternalAxiosRequestConfig | undefined
      const generation = Number(sent?.authGeneration ?? NaN)
      const token = String(sent?.authToken ?? '')
      const userStore = useUserStore()
      const currentToken = String(toValue(userStore.token) || '')
      const currentGeneration = Number(toValue(userStore.authGeneration) || 0)
      if (currentGeneration !== generation || currentToken !== token) {
        return Promise.reject(error)
      }
      // 旧后端缺少助手接口时，404 的错误分派可能变成 401。
      // 只有用户信息接口也拒绝当前会话时，才由其自身的拦截器执行退出。
      if (sent?.method === 'get' && sent.url === '/agent/capabilities') {
        if (token && !isHandling401) {
          void service.get('/auth/userinfo').catch(() => undefined)
        }
        return Promise.reject(error)
      }
      if (!isHandling401) {
        isHandling401 = true
        ElMessage.error('未授权，请重新登录')
        userStore.discardSessionIfCurrent(generation, token)
        setTimeout(() => {
          isHandling401 = false
        }, 1000)
        const current = new URL(window.location.href).hash.slice(1)
        const redirect = current.startsWith('/') && !current.startsWith('/login')
          ? '?redirect=' + encodeURIComponent(current) : ''
        window.location.href = '#/login' + redirect
      }
    }

    return Promise.reject(error)
  }
)

export default service
