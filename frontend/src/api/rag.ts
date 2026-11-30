import { api } from '@/api/http'

export interface RagSearchResult {
  noteId: string
  title: string
  heading: string | null
  content: string
  score: number
}

export interface RagSearchResponse {
  results: RagSearchResult[]
}

export interface RagSettings {
  provider: string
  baseUrl: string
  model: string
  dimension: number
  totalNotes: number
  indexedNotes: number
  pendingNotes: number
  processingNotes: number
  failedNotes: number
}

export interface ReindexResponse {
  queued: number
}

export function searchNotes(query: string, topK: number): Promise<RagSearchResponse> {
  return api.get<RagSearchResponse>('/rag/search', { params: { query, topK } })
}

export function getRagSettings(): Promise<RagSettings> {
  return api.get<RagSettings>('/rag/settings')
}

export function reindexNotes(): Promise<ReindexResponse> {
  return api.post<ReindexResponse>('/rag/reindex')
}
