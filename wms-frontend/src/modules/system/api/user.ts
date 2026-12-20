import request from '@/utils/request'
import type { PageResult } from './menu'

// ==================== 类型定义 ====================

/**
 * 用户接口
 */
export interface User {
  id?: string
  username: string
  nickname?: string
  email?: string
  phone?: string
  avatar?: string
  status?: number
  createTime?: string
  updateTime?: string
}

/**
 * 用户查询参数
 */
export interface UserQueryParams {
  username?: string
  nickname?: string
  phone?: string
  email?: string
  status?: number
  pageNum?: number
  pageSize?: number
}

/**
 * 用户创建参数
 */
export interface UserCreateParams {
  username: string
  password: string
  nickname?: string
  email?: string
  phone?: string
  status?: number
}

/**
 * 用户更新参数
 */
export interface UserUpdateParams {
  id: string
  username?: string
  nickname?: string
  email?: string
  phone?: string
  status?: number
}

// ==================== API接口 ====================

/**
 * 用户API
 */
export const userApi = {


  /**
   * 分页查询用户列表
   */
  getUserList: (params?: UserQueryParams) => {
    return request.get<PageResult<User>>('/sys/user/list', { params })
  },

  /**
   * 根据ID获取用户详情
   */
  getUserById: (id: string) => {
    return request.post<User>('/sys/user/get-by-id', { userId: id })
  },

  /**
   * 新增用户
   */
  createUser: (data: UserCreateParams) => {
    return request.post<User>('/sys/user', data)
  },

  /**
   * 修改用户
   */
  updateUser: (data: UserUpdateParams) => {
    return request.put<User>('/sys/user', data)
  },

  /**
   * 删除用户
   */
  deleteUser: (id: string) => {
    return request.post('/sys/user/delete', { userId: id })
  },

  /**
   * 重置用户密码
   */
  resetPassword: (userId: string, newPassword: string) => {
    return request.post('/sys/user/reset-password', { userId, newPassword })
  },

  /**
   * 分配角色给用户
   */
  assignRoles: (userId: string, roleIds: string[]) => {
    return request.post('/sys/user/assign-roles', { userId, roleIds })
  },

  /**
   * 获取用户的角色ID列表
   */
  getUserRoleIds: (userId: string) => {
    return request.post<string[]>('/sys/user/role-ids', { userId })
  }
}
