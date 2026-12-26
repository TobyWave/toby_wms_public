export interface User {
  id: string
  username: string
  nickname: string
  email?: string
  phone?: string
  avatar?: string
  roleCodes?: string[]
  buttonIds?: string[]
}

export interface LoginRequest {
  username: string
  password: string
}

export interface LoginResponse {
  token: string
  tokenType: string
  expiresIn: number
  userInfo: User
  buttonIds?: string[] // 用户有权限的按钮ID列表
}

export interface Menu {
  id: string
  name: string
  path: string
  component?: string
  icon?: string
  type: number
  parentId: string
  orderNum: number
  children?: Menu[]
}

export interface ApiResponse<T = any> {
  code: number
  message: string
  data: T
}
