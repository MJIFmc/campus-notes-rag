import { api } from '@/api/http'

export interface GraphNode {
  noteId: string
  title: string
  folderId: string | null
}

export interface GraphEdge {
  sourceNoteId: string
  targetNoteId: string
}

export interface GraphData {
  nodes: GraphNode[]
  edges: GraphEdge[]
}

export function getGraph(): Promise<GraphData> {
  return api.get<GraphData>('/graph')
}
