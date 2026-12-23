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
})

const GENERIC_ERROR_MESSAGE = '服务暂时不可用'

// Error responses normally carry a JSON envelope, but blob downloads surface
// their error body as a Blob, so read it back before falling back.
async function resolveErrorMessage(data: ApiEnvelope<unknown> | Blob | undefined): Promise<string> {
  if (data instanceof Blob) {
    try {
      const parsed: unknown = JSON.parse(await data.text())
      if (parsed && typeof parsed === 'object' && 'message' in parsed) {
        const { message } = parsed as { message?: unknown }
        if (typeof message === 'string' && message) return message
      }
    } catch {
      // Not a JSON error envelope.
    }
    return GENERIC_ERROR_MESSAGE
  }
  return data?.message ?? GENERIC_ERROR_MESSAGE
}

client.interceptors.request.use((config) => {
  const token = localStorage.getItem(TOKEN_KEY)
  if (token) config.headers.Authorization = `Bearer ${token}`
  return config
})

client.interceptors.response.use(
  (response) => response,
  async (error: AxiosError<ApiEnvelope<unknown> | Blob>) => {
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
    const message = await resolveErrorMessage(error.response?.data)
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
  patch: <T>(url: string, data?: unknown, config?: AxiosRequestConfig) =>
    apiRequest<T>({ ...config, method: 'PATCH', url, data }),
  del: <T>(url: string, config?: AxiosRequestConfig) =>
    apiRequest<T>({ ...config, method: 'DELETE', url }),
}

export interface DownloadedBlob {
  blob: Blob
  filename: string | null
  contentType: string | null
}

/** Authenticated multipart upload through the shared client (keeps JWT and 401 handling). */
export function apiUpload<T>(
  url: string,
  formData: FormData,
  onUploadProgress?: AxiosRequestConfig['onUploadProgress'],
): Promise<T> {
  return apiRequest<T>({ method: 'POST', url, data: formData, onUploadProgress })
}

/**
 * Authenticated binary download. Never build a public URL for protected files:
 * the shared client adds the bearer token and intercepts 401 like JSON calls.
 */
export async function apiDownload(url: string): Promise<DownloadedBlob> {
  const response = await client.get<Blob>(url, { responseType: 'blob' })
  const disposition = response.headers['content-disposition']
  const contentType = response.headers['content-type']
  return {
    blob: response.data,
    filename: filenameFromContentDisposition(typeof disposition === 'string' ? disposition : null),
    contentType: typeof contentType === 'string' ? contentType : null,
  }
}

/** Prefer RFC 5987 `filename*`, then fall back to the plain `filename` parameter. */
export function filenameFromContentDisposition(header: string | null | undefined): string | null {
  if (!header) return null

  const extendedMatch = /filename\*\s*=\s*([^;]+)/i.exec(header)
  const extendedValue = extendedMatch?.[1]?.trim().replace(/^"|"$/g, '')
  if (extendedValue) {
    const parts = extendedValue.split("'")
    const encoded = parts.length >= 3 ? parts.slice(2).join("'") : extendedValue
    if (encoded) {
      try {
        return decodeURIComponent(encoded)
      } catch {
        // Malformed percent-encoding; fall through to the plain filename.
      }
    }
  }

  const quotedMatch = /filename\s*=\s*"([^"]*)"/i.exec(header)
  const quotedValue = quotedMatch?.[1]?.trim()
  if (quotedValue) return quotedValue

  const plainMatch = /filename\s*=\s*([^;]+)/i.exec(header)
  const plainValue = plainMatch?.[1]?.trim()
  return plainValue || null
}
