import request from '@/utils/request'
import type { LoginRequest, LoginResponse, User } from '@/types'

export interface ProfileUpdateParams {
  nickname?: string
  email?: string
  phone?: string
  avatar?: string
}

export interface PasswordChangeParams {
  oldPassword: string
  newPassword: string
  confirmPassword: string
}

export const authApi = {
  login(data: LoginRequest): Promise<LoginResponse> {
    return request({
      url: '/auth/login',
      method: 'post',
      data
    })
  },

  logout(): Promise<void> {
    return request({
      url: '/auth/logout',
      method: 'post'
    })
  },

  getUserInfo(): Promise<User> {
    return request({
      url: '/auth/userinfo',
      method: 'get'
    })
  },

  updateProfile(data: ProfileUpdateParams): Promise<User> {
    return request({
      url: '/auth/profile',
      method: 'put',
      data
    })
  },

  changePassword(data: PasswordChangeParams): Promise<void> {
    return request({
      url: '/auth/password',
      method: 'post',
      data
    })
  }
}