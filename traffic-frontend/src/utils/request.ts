import axios, { type AxiosError, type AxiosRequestConfig } from 'axios'
import { ElMessage } from 'element-plus'

import { clearAuthStorage, readToken } from '@/utils/auth'

export interface ApiEnvelope<T> {
  code: number
  message: string
  data: T
}

const service = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL ?? '/api',
  timeout: 10000
})

service.interceptors.request.use((config) => {
  const token = readToken()
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

service.interceptors.response.use(
  (response) => {
    const payload = response.data as ApiEnvelope<unknown>
    if (typeof payload?.code === 'number') {
      if (payload.code === 0) {
        return payload.data
      }
      ElMessage.error(payload.message || '请求失败')
      if (payload.code === 401) {
        clearAuthStorage()
        window.location.href = '/login'
      }
      return Promise.reject(new Error(payload.message || '请求失败'))
    }
    return response.data
  },
  (error: AxiosError<ApiEnvelope<unknown>>) => {
    const code = error.response?.status
    const message = error.response?.data?.message || error.message || '网络异常'
    if (code === 401) {
      clearAuthStorage()
      window.location.href = '/login'
    }
    ElMessage.error(message)
    return Promise.reject(error)
  }
)

export default function request<T>(config: AxiosRequestConfig) {
  return service.request<unknown, T>(config)
}
