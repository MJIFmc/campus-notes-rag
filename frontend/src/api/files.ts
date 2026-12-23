import { api, apiDownload, apiUpload } from '@/api/http'

export interface FileAsset {
  fileId: string
  name: string
  contentType: string
  size: number
  createdAt: string
}

export interface FileListResponse {
  items: FileAsset[]
}

export interface FileDeleteResponse {
  deleted: boolean
}

export const FILE_MAX_SIZE_BYTES = 20 * 1024 * 1024
export const FILE_MAX_SIZE_MB = 20
export const FILE_ALLOWED_EXTENSIONS = [
  'pdf',
  'docx',
  'txt',
  'md',
  'png',
  'jpg',
  'jpeg',
  'webp',
] as const

export const FILE_ACCEPT = FILE_ALLOWED_EXTENSIONS.map((extension) => `.${extension}`).join(',')

export function fileExtension(name: string): string {
  const dot = name.lastIndexOf('.')
  if (dot < 0 || dot === name.length - 1) return ''
  return name.slice(dot + 1).toLowerCase()
}

export function isAllowedExtension(extension: string): boolean {
  return (FILE_ALLOWED_EXTENSIONS as readonly string[]).includes(extension)
}

export function listFiles(): Promise<FileListResponse> {
  return api.get<FileListResponse>('/files')
}

export function uploadFile(file: File, onProgress?: (percent: number) => void): Promise<FileAsset> {
  const formData = new FormData()
  formData.append('file', file)
  return apiUpload<FileAsset>('/files', formData, (event) => {
    if (!onProgress) return
    const total = event.total ?? 0
    const percent = total > 0 ? (event.loaded / total) * 100 : (event.progress ?? 0) * 100
    onProgress(Math.max(0, Math.min(100, Math.round(percent))))
  })
}

export function deleteFile(fileId: string): Promise<FileDeleteResponse> {
  return api.del<FileDeleteResponse>(`/files/${encodeURIComponent(fileId)}`)
}

/** Persist a new top-to-bottom order for all of the current user's files. */
export function reorderFiles(fileIds: string[]): Promise<FileListResponse> {
  return api.put<FileListResponse>('/files/order', { fileIds })
}

/**
 * Fetch the file through the authenticated download endpoint and save it with
 * the server-provided name (Content-Disposition), falling back to the list item.
 */
export async function downloadFile(fileId: string, fallbackName?: string): Promise<void> {
  const { blob, filename } = await apiDownload(`/files/${encodeURIComponent(fileId)}/download`)
  saveBlob(blob, filename ?? fallbackName ?? `file-${fileId}`)
}

function saveBlob(blob: Blob, filename: string): void {
  const url = URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = url
  link.download = filename
  link.style.display = 'none'
  document.body.appendChild(link)
  link.click()
  link.remove()
  // Give the browser a tick to start the download before releasing the URL.
  setTimeout(() => URL.revokeObjectURL(url), 0)
}
