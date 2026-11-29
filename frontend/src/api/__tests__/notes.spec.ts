import { beforeEach, describe, expect, it, vi } from 'vitest'
import { api } from '@/api/http'
import {
  createFolder,
  createNote,
  createTag,
  deleteNote,
  getNote,
  listFolders,
  listNotes,
  listTags,
  updateNote,
} from '@/api/notes'
import type { Folder, NoteDetail, NoteList, NoteSaveResponse, Tag } from '@/api/notes'

vi.mock('@/api/http', () => ({
  api: {
    get: vi.fn(),
    post: vi.fn(),
    put: vi.fn(),
    del: vi.fn(),
  },
}))

const noteList: NoteList = {
  items: [
    { noteId: '1', title: '极限', folderId: '2', updatedAt: '2026-11-26T10:00:00', version: 2 },
  ],
  total: 1,
  page: 1,
}

const noteDetail: NoteDetail = {
  noteId: '1',
  title: '极限',
  contentMd: '# 极限',
  folderId: '2',
  version: 2,
  indexStatus: 'PENDING',
  tags: [{ tagId: '3', name: '高数' }],
  outgoingLinks: [],
  backlinks: [],
}

const saveResponse: NoteSaveResponse = {
  noteId: '1',
  version: 3,
  indexStatus: 'PENDING',
  linkWarnings: [],
}

const folder: Folder = { folderId: '2', parentId: null, name: '高数' }
const tag: Tag = { tagId: '3', name: '高数' }

describe('notes api', () => {
  beforeEach(() => {
    vi.clearAllMocks()
  })

  it('listNotes GETs /notes with keyword, folder, tag and paging params', async () => {
    vi.mocked(api.get).mockResolvedValue(noteList as never)

    const result = await listNotes({
      keyword: '极限',
      folderId: '2',
      tagId: '3',
      page: 2,
      pageSize: 10,
    })

    expect(api.get).toHaveBeenCalledWith('/notes', {
      params: { keyword: '极限', folderId: '2', tagId: '3', page: 2, pageSize: 10 },
    })
    expect(result).toEqual(noteList)
  })

  it('listNotes sends a tagId-only filter when a tag is selected', async () => {
    vi.mocked(api.get).mockResolvedValue(noteList as never)

    await listNotes({ tagId: '3', page: 1, pageSize: 20 })

    expect(api.get).toHaveBeenCalledWith('/notes', {
      params: { tagId: '3', page: 1, pageSize: 20 },
    })
  })

  it('getNote GETs /notes/{id} and returns the detail', async () => {
    vi.mocked(api.get).mockResolvedValue(noteDetail as never)

    const result = await getNote('1')

    expect(api.get).toHaveBeenCalledWith('/notes/1')
    expect(result).toEqual(noteDetail)
  })

  it('createNote POSTs /notes with the payload', async () => {
    vi.mocked(api.post).mockResolvedValue(saveResponse as never)
    const payload = { title: '未命名笔记', contentMd: '', folderId: '2', tagIds: ['3'] }

    const result = await createNote(payload)

    expect(api.post).toHaveBeenCalledWith('/notes', payload)
    expect(result).toEqual(saveResponse)
  })

  it('updateNote PUTs /notes/{id} with the versioned payload', async () => {
    vi.mocked(api.put).mockResolvedValue(saveResponse as never)
    const payload = {
      title: '极限',
      contentMd: '# 极限',
      folderId: '2',
      tagIds: ['3'],
      version: 2,
    }

    const result = await updateNote('1', payload)

    expect(api.put).toHaveBeenCalledWith('/notes/1', payload)
    expect(result).toEqual(saveResponse)
  })

  it('deleteNote DELETEs /notes/{id} with the version query', async () => {
    vi.mocked(api.del).mockResolvedValue({ deleted: true } as never)

    const result = await deleteNote('1', 2)

    expect(api.del).toHaveBeenCalledWith('/notes/1', { params: { version: 2 } })
    expect(result).toEqual({ deleted: true })
  })

  it('listFolders GETs /folders and unwraps items', async () => {
    vi.mocked(api.get).mockResolvedValue({ items: [folder] } as never)

    const result = await listFolders()

    expect(api.get).toHaveBeenCalledWith('/folders')
    expect(result).toEqual({ items: [folder] })
  })

  it('createFolder POSTs /folders with name and parentId', async () => {
    vi.mocked(api.post).mockResolvedValue(folder as never)

    const result = await createFolder({ name: '高数', parentId: '9' })

    expect(api.post).toHaveBeenCalledWith('/folders', { name: '高数', parentId: '9' })
    expect(result).toEqual(folder)
  })

  it('listTags GETs /tags and unwraps items', async () => {
    vi.mocked(api.get).mockResolvedValue({ items: [tag] } as never)

    const result = await listTags()

    expect(api.get).toHaveBeenCalledWith('/tags')
    expect(result).toEqual({ items: [tag] })
  })

  it('createTag POSTs /tags with the name', async () => {
    vi.mocked(api.post).mockResolvedValue(tag as never)

    const result = await createTag({ name: '高数' })

    expect(api.post).toHaveBeenCalledWith('/tags', { name: '高数' })
    expect(result).toEqual(tag)
  })
})
