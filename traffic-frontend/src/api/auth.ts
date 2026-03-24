import request from '@/utils/request'

export interface MenuNode {
  id: number
  parentId: number
  name: string
  path: string
  component?: string
  icon?: string
  sortOrder: number
  permissionCode?: string
  menuType: string
  visible: number
  children: MenuNode[]
}

export interface CurrentUserProfile {
  id: number
  username: string
  nickname: string
  roleId: number
  roleName: string
  roleCode: string
  permissions: string[]
  menus: MenuNode[]
}

export interface LoginPayload {
  username: string
  password: string
}

export interface LoginResponse {
  token: string
  profile: CurrentUserProfile
}

export function loginApi(payload: LoginPayload) {
  return request<LoginResponse>({
    url: '/auth/login',
    method: 'post',
    data: payload
  })
}

export function getProfileApi() {
  return request<CurrentUserProfile>({
    url: '/auth/me',
    method: 'get'
  })
}

export function logoutApi() {
  return request<void>({
    url: '/auth/logout',
    method: 'post'
  })
}
