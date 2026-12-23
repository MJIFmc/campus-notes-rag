import { api } from '@/api/http'

export interface AiChatSource {
  noteId: string
  title: string
  heading: string | null
  score: number
}

export interface AiChatResponse {
  answer: string
  sources: AiChatSource[]
}

export type AiApiKeySource = 'runtime' | 'environment' | 'none'

export interface AiSettings {
  provider: string
  baseUrl: string
  model: string
  configured: boolean
  /** Fixed mask when a key is configured; never contains the real key. */
  apiKeyMasked: string
  apiKeySource: AiApiKeySource
  runtimeOverride: boolean
  canEdit: boolean
  updatedAt: string | null
}

export interface AiSettingsUpdatePayload {
  provider: string
  baseUrl: string
  model: string
  apiKey?: string
  clearApiKey?: boolean
}

export interface AiSettingsTestPayload {
  provider?: string
  baseUrl?: string
  model?: string
  apiKey?: string
}

export interface AiSettingsTestResponse {
  ok: boolean
}

export function askAi(question: string, topK: number): Promise<AiChatResponse> {
  return api.post<AiChatResponse>('/ai/chat', { question, topK })
}

export function getAiSettings(): Promise<AiSettings> {
  return api.get<AiSettings>('/ai/settings')
}

export function updateAiSettings(payload: AiSettingsUpdatePayload): Promise<AiSettings> {
  return api.patch<AiSettings>('/ai/settings', payload)
}

export function clearAiSettings(): Promise<AiSettings> {
  return api.del<AiSettings>('/ai/settings')
}

export function testAiSettings(payload: AiSettingsTestPayload): Promise<AiSettingsTestResponse> {
  return api.post<AiSettingsTestResponse>('/ai/settings/test', payload)
}
