import { api } from '@/api/http'

export interface Tag {
  tagId: string
  name: string
}

export interface Folder {
  folderId: string
  parentId: string | null
  name: string
}

export interface NoteSummary {
  noteId: string
  title: string
  folderId: string | null
  updatedAt: string
  version: number
}

export interface NoteLink {
  noteId: string
  title: string
}

export interface NoteDetail {
  noteId: string
  title: string
  contentMd: string
  folderId: string | null
  version: number
  indexStatus: string
  tags: Tag[]
  outgoingLinks: NoteLink[]
  backlinks: NoteLink[]
}

export interface NoteList {
  items: NoteSummary[]
  total: number
  page: number
}

export interface NoteSaveResponse {
  noteId: string
  version: number
  indexStatus: string
  linkWarnings: string[]
}

export interface NoteDeleteResponse {
  deleted: boolean
}

export interface NoteListParams {
  keyword?: string
  folderId?: string
  tagId?: string
  page: number
  pageSize: number
}

export interface CreateNotePayload {
  title: string
  contentMd: string
  folderId: string | null
  tagIds: string[]
}

export interface UpdateNotePayload {
  title: string
  contentMd: string
  folderId: string | null
  tagIds: string[]
  version: number
}

export interface CreateFolderPayload {
  name: string
  parentId?: string | null
}

export interface CreateTagPayload {
  name: string
}

export function listNotes(params: NoteListParams): Promise<NoteList> {
  return api.get<NoteList>('/notes', { params })
}

export function getNote(noteId: string): Promise<NoteDetail> {
  return api.get<NoteDetail>(`/notes/${noteId}`)
}

export function createNote(payload: CreateNotePayload): Promise<NoteSaveResponse> {
  return api.post<NoteSaveResponse>('/notes', payload)
}

export function updateNote(noteId: string, payload: UpdateNotePayload): Promise<NoteSaveResponse> {
  return api.put<NoteSaveResponse>(`/notes/${noteId}`, payload)
}

export function deleteNote(noteId: string, version: number): Promise<NoteDeleteResponse> {
  return api.del<NoteDeleteResponse>(`/notes/${noteId}`, { params: { version } })
}

export function listFolders(): Promise<{ items: Folder[] }> {
  return api.get<{ items: Folder[] }>('/folders')
}

export function createFolder(payload: CreateFolderPayload): Promise<Folder> {
  return api.post<Folder>('/folders', payload)
}

export function listTags(): Promise<{ items: Tag[] }> {
  return api.get<{ items: Tag[] }>('/tags')
}

export function createTag(payload: CreateTagPayload): Promise<Tag> {
  return api.post<Tag>('/tags', payload)
}
