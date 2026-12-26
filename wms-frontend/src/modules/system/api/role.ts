import request from '@/utils/request'
import type { PageResult } from './menu'

// ==================== 类型定义 ====================

/**
 * 角色接口
 */
export interface Role {
  id?: string
  name: string
  code: string
  description?: string
  status?: number
  createTime?: string
  updateTime?: string
}

/**
 * 菜单权限树节点
 */
export interface MenuTreeNode {
  id: string
  name: string
  type: number // 1-目录, 2-菜单, 3-按钮
  typeCode?: string
  buttonType?: 'main' | 'detail' | 'dialog'
  detailTableIndex?: number
  detailTableLabel?: string
  url?: string
  icon?: string
  parentId?: string
  sortNumber?: number
  selected?: boolean
  children?: MenuTreeNode[]
}

/**
 * 角色查询参数
 */
export interface RoleQueryParams {
  name?: string
  code?: string
  status?: number
  pageNum?: number
  pageSize?: number
}

/**
 * 角色创建参数
 */
export interface RoleCreateParams {
  name: string
  code: string
  description?: string
  status?: number
}

/**
 * 角色更新参数
 */
export interface RoleUpdateParams {
  id: string
  name?: string
  code?: string
  description?: string
  status?: number
}

// ==================== API接口 ====================

/**
 * 角色API
 */
export const roleApi = {
  /**
   * 分页查询角色列表
   */
  getRoleList: (params?: RoleQueryParams) => {
    return request.get<PageResult<Role>>('/sys/role/list', { params })
  },

  /**
   * 根据ID获取角色详情
   */
  getRoleById: (id: string) => {
    return request.post<Role>('/sys/role/get-by-id', { roleId: id })
  },

  /**
   * 新增角色
   */
  createRole: (data: RoleCreateParams) => {
    return request.post<Role>('/sys/role', data)
  },

  /**
   * 修改角色
   */
  updateRole: (data: RoleUpdateParams) => {
    return request.put<Role>('/sys/role', data)
  },

  /**
   * 删除角色
   */
  deleteRole: (id: string) => {
    return request.post('/sys/role/delete', { roleId: id })
  },

  /**
   * 分配菜单和按钮权限给角色
   */
  assignMenus: (roleId: string, menuIds: string[], buttonIds: string[]) => {
    return request.post('/sys/role/assign-menus', {
      roleId,
      menuIds,
      buttonIds
    })
  },

  /**
   * 获取角色的菜单ID列表
   */
  getRoleMenuIds: (roleId: string) => {
    return request.post<string[]>('/sys/role/menu-ids', { roleId })
  },

  /**
   * 获取角色的菜单权限树（包含按钮）
   */
  getRoleMenuTree: (roleId: string, locale?: string) => {
    return request.post<MenuTreeNode[]>('/sys/role/menu-tree', {
      roleId,
      locale: locale || 'zh-CN'
    })
  }
}
