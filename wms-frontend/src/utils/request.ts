import axios, { type AxiosInstance, type AxiosRequestConfig } from 'axios'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/store/modules/user'
import { toValue } from 'vue'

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

// 清除用户认证状态的本地方法（不调用服务器）
const clearAuth = () => {
  localStorage.removeItem('token')
  localStorage.removeItem('userInfo')
  localStorage.removeItem('buttonIds')
}

service.interceptors.request.use(
  config => {
    const userStore = useUserStore()
    const token = toValue(userStore.token)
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
      return Promise.reject(new Error(message || '请求失败'))
    }
  },
  error => {
    if (error.response) {
      const { status, data } = error.response

      switch (status) {
        case 401:
          // 防止重复处理401错误
          if (!isHandling401) {
            isHandling401 = true
            ElMessage.error('未授权，请重新登录')
            // 直接清除本地状态，不调用服务器logout接口（避免循环）
            clearAuth()
            // 延迟重置标志位，确保所有401请求都已被处理
            setTimeout(() => {
              isHandling401 = false
            }, 1000)
            // 跳转到登录页
            window.location.href = '/login'
          }
          break
        case 403:
          ElMessage.error('拒绝访问')
          break
        case 404:
          ElMessage.error('请求的资源不存在')
          break
        case 500:
          ElMessage.error('服务器内部错误')
          break
        default:
          ElMessage.error(data?.message || '请求失败')
      }
    } else if (error.request) {
      ElMessage.error('网络错误，请检查网络连接')
    } else {
      ElMessage.error('请求配置错误')
    }

    return Promise.reject(error)
  }
)

export default service
