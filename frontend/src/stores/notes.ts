import { ref } from 'vue'
import { defineStore } from 'pinia'
import {
  createFolder as createFolderApi,
  createNote as createNoteApi,
  createTag as createTagApi,
  deleteNote as deleteNoteApi,
  getNote,
  listFolders,
  listNotes,
  listTags,
  updateNote,
} from '@/api/notes'
import type { Folder, NoteDetail, NoteSummary, Tag } from '@/api/notes'

export const useNotesStore = defineStore('notes', () => {
  const folders = ref<Folder[]>([])
  const tags = ref<Tag[]>([])
  const notes = ref<NoteSummary[]>([])
  const total = ref(0)
  const page = ref(1)
  const pageSize = ref(20)
  const keyword = ref('')
  const folderId = ref<string | null>(null)
  const tagId = ref<string | null>(null)
  const selectedNote = ref<NoteDetail | null>(null)
  const loading = ref(false)

  let latestListRequest = 0
  let latestOpenRequest = 0
  let pendingLoads = 0

  function beginLoading() {
    pendingLoads += 1
    loading.value = true
  }

  function endLoading() {
    pendingLoads -= 1
    if (pendingLoads <= 0) {
      pendingLoads = 0
      loading.value = false
    }
  }

  async function loadNotes() {
    const requestId = ++latestListRequest
    beginLoading()
    try {
      const result = await listNotes({
        keyword: keyword.value.trim() || undefined,
        folderId: folderId.value ?? undefined,
        tagId: tagId.value ?? undefined,
        page: page.value,
        pageSize: pageSize.value,
      })
      if (requestId !== latestListRequest) return
      notes.value = result.items
      total.value = result.total
      page.value = result.page
    } finally {
      endLoading()
    }
  }

  async function loadWorkspace() {
    beginLoading()
    try {
      const [folderResult, tagResult] = await Promise.all([listFolders(), listTags()])
      folders.value = folderResult.items
      tags.value = tagResult.items
      await loadNotes()
    } finally {
      endLoading()
    }
  }

  async function selectAll() {
    folderId.value = null
    tagId.value = null
    page.value = 1
    await loadNotes()
  }

  async function selectFolder(id: string | null) {
    folderId.value = id
    tagId.value = null
    page.value = 1
    await loadNotes()
  }

  async function selectTag(id: string | null) {
    tagId.value = id
    folderId.value = null
    page.value = 1
    await loadNotes()
  }

  async function setKeyword(value: string) {
    keyword.value = value.trim()
    page.value = 1
    await loadNotes()
  }

  async function setPage(value: number) {
    page.value = value
    await loadNotes()
  }

  async function openNote(id: string) {
    const requestId = ++latestOpenRequest
    const note = await getNote(id)
    if (requestId === latestOpenRequest) selectedNote.value = note
    return note
  }

  async function createNote() {
    const saved = await createNoteApi({
      title: '未命名笔记',
      contentMd: '',
      folderId: folderId.value,
      tagIds: [],
    })
    await loadNotes()
    return openNote(saved.noteId)
  }

  async function saveNote(payload?: {
    title: string
    contentMd: string
    folderId: string | null
    tagIds: string[]
  }) {
    const current = selectedNote.value
    if (!current) throw new Error('未选择笔记')
    const saved = await updateNote(current.noteId, {
      title: payload ? payload.title : current.title,
      contentMd: payload ? payload.contentMd : current.contentMd,
      folderId: payload ? payload.folderId : current.folderId,
      tagIds: payload ? payload.tagIds : current.tags.map((tag) => tag.tagId),
      version: current.version,
    })
    await loadNotes()
    return openNote(saved.noteId)
  }

  async function deleteNote(expected?: { noteId: string; version: number }) {
    const current = selectedNote.value
    if (!current) throw new Error('未选择笔记')
    // Guard against deleting a note other than the one the user confirmed:
    // an in-flight openNote may have replaced the selection by now.
    if (expected && (current.noteId !== expected.noteId || current.version !== expected.version)) {
      throw new Error('笔记已更新，请重新确认删除')
    }
    await deleteNoteApi(current.noteId, current.version)
    selectedNote.value = null
    await loadNotes()
  }

  async function createFolder(name: string) {
    const created = await createFolderApi({ name, parentId: folderId.value })
    const result = await listFolders()
    folders.value = result.items
    return created
  }

  async function createTag(name: string) {
    const created = await createTagApi({ name })
    const result = await listTags()
    tags.value = result.items
    return created
  }

  return {
    folders,
    tags,
    notes,
    total,
    page,
    pageSize,
    keyword,
    folderId,
    tagId,
    selectedNote,
    loading,
    loadWorkspace,
    loadNotes,
    selectAll,
    selectFolder,
    selectTag,
    setKeyword,
    setPage,
    openNote,
    createNote,
    saveNote,
    deleteNote,
    createFolder,
    createTag,
  }
})
