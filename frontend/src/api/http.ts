import axios from 'axios'
import type { AxiosRequestConfig, AxiosError } from 'axios'
import { TOKEN_KEY } from '@/api/token'

export interface ApiEnvelope<T> {
  code: string
  message: string
  data: T
  requestId: string
}

let unauthorizedHandler: (() => void) | null = null
let handlingUnauthorized = false

export function setUnauthorizedHandler(handler: () => void) {
  unauthorizedHandler = handler
}

export function isAuthEndpoint(url?: string): boolean {
  return Boolean(url && (url.includes('/auth/login') || url.includes('/auth/register')))
}

const client = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL ?? '/api',
  headers: { 'Content-Type': 'application/json' },
})

client.interceptors.request.use((config) => {
  const token = localStorage.getItem(TOKEN_KEY)
  if (token) config.headers.Authorization = `Bearer ${token}`
  return config
})

client.interceptors.response.use(
  (response) => response,
  (error: AxiosError<ApiEnvelope<unknown>>) => {
    const status = error.response?.status
    const url = error.config?.url
    if (status === 401 && !isAuthEndpoint(url) && unauthorizedHandler && !handlingUnauthorized) {
      handlingUnauthorized = true
      try {
        unauthorizedHandler()
      } finally {
        setTimeout(() => {
          handlingUnauthorized = false
        }, 0)
      }
    }
    const message = error.response?.data?.message ?? '服务暂时不可用'
    return Promise.reject(new Error(message))
  },
)

export async function apiRequest<T>(config: AxiosRequestConfig): Promise<T> {
  const response = await client.request<ApiEnvelope<T>>(config)
  const envelope = response.data
  if (envelope.code !== 'OK') throw new Error(envelope.message)
  return envelope.data
}

export const api = {
  get: <T>(url: string, config?: AxiosRequestConfig) =>
    apiRequest<T>({ ...config, method: 'GET', url }),
  post: <T>(url: string, data?: unknown, config?: AxiosRequestConfig) =>
    apiRequest<T>({ ...config, method: 'POST', url, data }),
  put: <T>(url: string, data?: unknown, config?: AxiosRequestConfig) =>
    apiRequest<T>({ ...config, method: 'PUT', url, data }),
  del: <T>(url: string, config?: AxiosRequestConfig) =>
    apiRequest<T>({ ...config, method: 'DELETE', url }),
}
