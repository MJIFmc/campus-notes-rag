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

export interface AiSettings {
  provider: string
  baseUrl: string
  model: string
  configured: boolean
}

export function askAi(question: string, topK: number): Promise<AiChatResponse> {
  return api.post<AiChatResponse>('/ai/chat', { question, topK })
}

export function getAiSettings(): Promise<AiSettings> {
  return api.get<AiSettings>('/ai/settings')
}
