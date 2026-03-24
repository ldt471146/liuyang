import request from '@/utils/request'
import type { MenuNode } from '@/api/auth'

export interface PageResponse<T> {
  records: T[]
  total: number
  current: number
  size: number
}

export interface RecentLog {
  id: number
  action: string
  operator: string
  ip: string
  createdAt: string
}

export interface DashboardOverview {
  userCount: number
  roleCount: number
  menuCount: number
  recentLogs: RecentLog[]
}

export interface UserRecord {
  id: number
  username: string
  nickname: string
  roleId: number
  roleName: string
  status: number
  lastLoginAt?: string
  createdAt?: string
}

export interface UserPayload {
  username: string
  password?: string
  nickname: string
  roleId?: number
  status: number
}

export interface RoleRecord {
  id: number
  name: string
  code: string
  permissions?: string
  remark?: string
  status: number
  userCount?: number
  permissionCount?: number
  boundUsers?: string
  createdAt?: string
}

export interface RolePayload {
  name: string
  code: string
  permissions?: string
  remark?: string
  status: number
}

export interface RoleOption {
  id: number
  name: string
  code: string
}

export interface MenuPayload {
  parentId?: number
  name: string
  path: string
  component?: string
  icon?: string
  sortOrder: number
  permissionCode?: string
  menuType: string
  visible: number
}

export function getOverviewApi() {
  return request<DashboardOverview>({
    url: '/system/overview',
    method: 'get'
  })
}

export function getUsersApi(params: Record<string, unknown>) {
  return request<PageResponse<UserRecord>>({
    url: '/system/users',
    method: 'get',
    params
  })
}

export function createUserApi(data: UserPayload) {
  return request<void>({
    url: '/system/users',
    method: 'post',
    data
  })
}

export function updateUserApi(id: number, data: UserPayload) {
  return request<void>({
    url: `/system/users/${id}`,
    method: 'put',
    data
  })
}

export function deleteUserApi(id: number) {
  return request<void>({
    url: `/system/users/${id}`,
    method: 'delete'
  })
}

export function getRolesApi(params: Record<string, unknown>) {
  return request<PageResponse<RoleRecord>>({
    url: '/system/roles',
    method: 'get',
    params
  })
}

export function getRoleOptionsApi() {
  return request<RoleOption[]>({
    url: '/system/roles/options',
    method: 'get'
  })
}

export function createRoleApi(data: RolePayload) {
  return request<void>({
    url: '/system/roles',
    method: 'post',
    data
  })
}

export function updateRoleApi(id: number, data: RolePayload) {
  return request<void>({
    url: `/system/roles/${id}`,
    method: 'put',
    data
  })
}

export function deleteRoleApi(id: number) {
  return request<void>({
    url: `/system/roles/${id}`,
    method: 'delete'
  })
}

export function getMenuTreeApi() {
  return request<MenuNode[]>({
    url: '/system/menus/tree',
    method: 'get'
  })
}

export function createMenuApi(data: MenuPayload) {
  return request<void>({
    url: '/system/menus',
    method: 'post',
    data
  })
}

export function updateMenuApi(id: number, data: MenuPayload) {
  return request<void>({
    url: `/system/menus/${id}`,
    method: 'put',
    data
  })
}

export function deleteMenuApi(id: number) {
  return request<void>({
    url: `/system/menus/${id}`,
    method: 'delete'
  })
}
