import { flushPromises, mount } from '@vue/test-utils'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { createPinia, setActivePinia, type Pinia } from 'pinia'
import { defineComponent, h, nextTick } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import NotesView from '@/views/NotesView.vue'
import { deleteNote as deleteNoteApi, listFolders, listNotes, listTags } from '@/api/notes'
import { useNotesStore } from '@/stores/notes'
import type { NoteDetail } from '@/api/notes'

vi.mock('@/utils/markdownConfig', () => ({}))

vi.mock('@/api/notes', () => ({
  listNotes: vi.fn(),
  getNote: vi.fn(),
  createNote: vi.fn(),
  updateNote: vi.fn(),
  deleteNote: vi.fn(),
  listFolders: vi.fn(),
  createFolder: vi.fn(),
  listTags: vi.fn(),
  createTag: vi.fn(),
}))

vi.mock('vue-router', () => ({
  useRouter: () => ({ push: vi.fn() }),
  useRoute: () => ({ query: {} }),
}))

const noteA: NoteDetail = {
  noteId: 'n1',
  title: '极限',
  contentMd: '# 极限',
  folderId: null,
  version: 3,
  indexStatus: 'PENDING',
  tags: [],
  outgoingLinks: [],
  backlinks: [],
}
const noteB: NoteDetail = {
  noteId: 'n2',
  title: '积分',
  contentMd: '# 积分',
  folderId: null,
  version: 1,
  indexStatus: 'PENDING',
  tags: [],
  outgoingLinks: [],
  backlinks: [],
}

const NoteEditorStub = defineComponent({
  name: 'NoteEditor',
  props: {
    note: { type: Object, default: null },
    folders: { type: Array, default: () => [] },
    tags: { type: Array, default: () => [] },
    saving: { type: Boolean, default: false },
  },
  emits: ['save', 'delete', 'open-wiki', 'dirty-change'],
  render: () => h('div', { class: 'note-editor-stub' }),
})

const NoteExplorerStub = defineComponent({
  name: 'NoteExplorer',
  props: {
    folders: { type: Array, default: () => [] },
    tags: { type: Array, default: () => [] },
    notes: { type: Array, default: () => [] },
    total: { type: Number, default: 0 },
    selectedFolderId: { type: String, default: null },
    selectedTagId: { type: String, default: null },
    selectedNoteId: { type: String, default: null },
    keyword: { type: String, default: '' },
    username: { type: String, default: '' },
    role: { type: String, default: '' },
    loading: { type: Boolean, default: false },
  },
  emits: [
    'reset-navigation',
    'select-folder',
    'select-tag',
    'select-note',
    'search',
    'new-note',
    'create-folder',
    'create-tag',
    'open-graph',
    'open-about',
    'open-chat',
    'open-search',
    'open-files',
    'open-settings',
    'logout',
  ],
  render: () => h('div', { class: 'note-explorer-stub' }),
})

let pinia: Pinia

function mountView() {
  return mount(NotesView, {
    global: {
      plugins: [pinia],
      stubs: {
        NoteExplorer: NoteExplorerStub,
        NoteEditor: NoteEditorStub,
      },
    },
  })
}

function emitDelete(
  wrapper: ReturnType<typeof mountView>,
  payload: { noteId: string; version: number },
) {
  wrapper.findComponent(NoteEditorStub).vm.$emit('delete', payload)
}

function emitDirty(wrapper: ReturnType<typeof mountView>, dirty: boolean) {
  wrapper.findComponent(NoteEditorStub).vm.$emit('dirty-change', dirty)
}

function emitOpenWiki(wrapper: ReturnType<typeof mountView>, title: string) {
  wrapper.findComponent(NoteEditorStub).vm.$emit('open-wiki', title)
}

function emitSelectNote(wrapper: ReturnType<typeof mountView>, noteId: string) {
  wrapper.findComponent(NoteExplorerStub).vm.$emit('select-note', noteId)
}

function emitNewNote(wrapper: ReturnType<typeof mountView>) {
  wrapper.findComponent(NoteExplorerStub).vm.$emit('new-note')
}

function emitResetNavigation(wrapper: ReturnType<typeof mountView>) {
  wrapper.findComponent(NoteExplorerStub).vm.$emit('reset-navigation')
}

function emitSelectFolder(wrapper: ReturnType<typeof mountView>, folderId: string) {
  wrapper.findComponent(NoteExplorerStub).vm.$emit('select-folder', folderId)
}

function emitSelectTag(wrapper: ReturnType<typeof mountView>, tagId: string) {
  wrapper.findComponent(NoteExplorerStub).vm.$emit('select-tag', tagId)
}

function emitSearch(wrapper: ReturnType<typeof mountView>, keyword: string) {
  wrapper.findComponent(NoteExplorerStub).vm.$emit('search', keyword)
}

function emitCreateFolder(wrapper: ReturnType<typeof mountView>) {
  wrapper.findComponent(NoteExplorerStub).vm.$emit('create-folder')
}

describe('NotesView workspace load', () => {
  beforeEach(() => {
    vi.restoreAllMocks()
    vi.clearAllMocks()
    pinia = createPinia()
    setActivePinia(pinia)
    vi.mocked(listFolders).mockResolvedValue({ items: [] })
    vi.mocked(listTags).mockResolvedValue({ items: [] })
    vi.mocked(listNotes).mockResolvedValue({ items: [], total: 0, page: 1 })
    vi.spyOn(ElMessage, 'error').mockReturnValue({ close: vi.fn() })
  })

  it('opens the first note after loading the workspace when nothing is selected', async () => {
    vi.mocked(listNotes).mockResolvedValue({
      items: [
        {
          noteId: 'n1',
          title: '极限',
          folderId: null,
          updatedAt: '2026-11-26T12:00:00',
          version: 3,
        },
      ],
      total: 1,
      page: 1,
    })
    const store = useNotesStore()
    const openNote = vi.spyOn(store, 'openNote').mockResolvedValue(noteA)

    mountView()
    await flushPromises()
    await nextTick()
    await flushPromises()

    expect(openNote).toHaveBeenCalledWith('n1')
  })

  it('does not open a note when the workspace has no notes', async () => {
    const store = useNotesStore()
    const openNote = vi.spyOn(store, 'openNote')

    mountView()
    await flushPromises()
    await nextTick()
    await flushPromises()

    expect(openNote).not.toHaveBeenCalled()
  })
})

describe('NotesView explorer navigation', () => {
  beforeEach(() => {
    vi.restoreAllMocks()
    vi.clearAllMocks()
    pinia = createPinia()
    setActivePinia(pinia)
    vi.mocked(listFolders).mockResolvedValue({ items: [] })
    vi.mocked(listTags).mockResolvedValue({ items: [] })
    vi.mocked(listNotes).mockResolvedValue({ items: [], total: 0, page: 1 })
    vi.spyOn(ElMessageBox, 'prompt')
    vi.spyOn(ElMessage, 'success').mockReturnValue({ close: vi.fn() })
    vi.spyOn(ElMessage, 'error').mockReturnValue({ close: vi.fn() })
  })

  it('resets navigation when the explorer asks for all notes', async () => {
    const store = useNotesStore()
    const resetNavigation = vi.spyOn(store, 'resetNavigation').mockResolvedValue(undefined)
    const wrapper = mountView()
    await flushPromises()

    emitResetNavigation(wrapper)
    await flushPromises()

    expect(resetNavigation).toHaveBeenCalled()
  })

  it('selects a folder in the store', async () => {
    const store = useNotesStore()
    const selectFolder = vi.spyOn(store, 'selectFolder').mockResolvedValue(undefined)
    const wrapper = mountView()
    await flushPromises()

    emitSelectFolder(wrapper, 'f1')
    await flushPromises()

    expect(selectFolder).toHaveBeenCalledWith('f1')
  })

  it('selects a tag in the store', async () => {
    const store = useNotesStore()
    const selectTag = vi.spyOn(store, 'selectTag').mockResolvedValue(undefined)
    const wrapper = mountView()
    await flushPromises()

    emitSelectTag(wrapper, 't1')
    await flushPromises()

    expect(selectTag).toHaveBeenCalledWith('t1')
  })

  it('searches with the emitted keyword', async () => {
    const store = useNotesStore()
    const setKeyword = vi.spyOn(store, 'setKeyword').mockResolvedValue(undefined)
    const wrapper = mountView()
    await flushPromises()

    emitSearch(wrapper, '极限')
    await flushPromises()

    expect(setKeyword).toHaveBeenCalledWith('极限')
  })

  it('checks the full note set for duplicate wiki-link targets when filters are active', async () => {
    const store = useNotesStore()
    const wrapper = mountView()
    await flushPromises()
    store.selectedNote = noteA
    store.keyword = '隐藏'
    store.notes = [
      {
        noteId: 'n2',
        title: '重名',
        folderId: 'f1',
        updatedAt: '2026-11-29T10:00:00',
        version: 1,
      },
    ]
    const duplicated = [
      {
        noteId: 'n2',
        title: '重名',
        folderId: 'f1',
        updatedAt: '2026-11-29T10:00:00',
        version: 1,
      },
      {
        noteId: 'n3',
        title: '重名',
        folderId: 'f2',
        updatedAt: '2026-11-29T09:00:00',
        version: 1,
      },
    ]
    const findNotesByTitle = vi.spyOn(store, 'findNotesByTitle').mockResolvedValue(duplicated)
    const openNote = vi.spyOn(store, 'openNote')
    const warning = vi.spyOn(ElMessage, 'warning').mockReturnValue({ close: vi.fn() })

    emitOpenWiki(wrapper, '重名')
    await flushPromises()

    expect(findNotesByTitle).toHaveBeenCalledWith('重名')
    expect(warning).toHaveBeenCalledWith('标题「重名」对应多篇笔记，请从左侧选择')
    expect(openNote).not.toHaveBeenCalled()
  })

  it('opens the folder-qualified note named by a wiki link', async () => {
    const store = useNotesStore()
    const wrapper = mountView()
    await flushPromises()
    store.selectedNote = noteA
    store.folders = [
      { folderId: 'f1', parentId: null, name: '高数' },
      { folderId: 'f2', parentId: null, name: '积分' },
    ]
    store.notes = [
      {
        noteId: 'n2',
        title: '极限',
        folderId: 'f1',
        updatedAt: '2026-11-29T10:00:00',
        version: 1,
      },
      {
        noteId: 'n3',
        title: '极限',
        folderId: 'f2',
        updatedAt: '2026-11-29T09:00:00',
        version: 1,
      },
    ]
    const openNote = vi.spyOn(store, 'openNote').mockResolvedValue(noteB)

    emitOpenWiki(wrapper, '高数/极限')
    await flushPromises()

    expect(openNote).toHaveBeenCalledWith('n2')
  })

  it('prompts for a folder name and creates it in the current folder', async () => {
    const store = useNotesStore()
    const createFolder = vi.spyOn(store, 'createFolder').mockResolvedValue({
      folderId: 'f1',
      parentId: null,
      name: '高数',
    })
    const selectFolder = vi.spyOn(store, 'selectFolder')
    vi.mocked(ElMessageBox.prompt).mockResolvedValue({ value: '高数' } as never)
    const wrapper = mountView()
    await flushPromises()

    emitCreateFolder(wrapper)
    await flushPromises()

    expect(ElMessageBox.prompt).toHaveBeenCalledWith(
      '请输入名称',
      '新建文件夹',
      expect.objectContaining({ inputPlaceholder: '1-50 个字符' }),
    )
    expect(createFolder).toHaveBeenCalledWith('高数')
    expect(selectFolder).not.toHaveBeenCalled()
  })

  it('does not create a folder when the prompt is cancelled', async () => {
    const store = useNotesStore()
    const createFolder = vi.spyOn(store, 'createFolder')
    vi.mocked(ElMessageBox.prompt).mockRejectedValue(new Error('cancel'))
    const wrapper = mountView()
    await flushPromises()

    emitCreateFolder(wrapper)
    await flushPromises()

    expect(createFolder).not.toHaveBeenCalled()
  })
})

describe('NotesView delete flow', () => {
  beforeEach(() => {
    vi.restoreAllMocks()
    vi.clearAllMocks()
    pinia = createPinia()
    setActivePinia(pinia)
    vi.mocked(listFolders).mockResolvedValue({ items: [] })
    vi.mocked(listTags).mockResolvedValue({ items: [] })
    vi.mocked(listNotes).mockResolvedValue({ items: [], total: 0, page: 1 })
    vi.spyOn(ElMessageBox, 'confirm')
    vi.spyOn(ElMessage, 'success').mockReturnValue({ close: vi.fn() })
    vi.spyOn(ElMessage, 'warning').mockReturnValue({ close: vi.fn() })
    vi.spyOn(ElMessage, 'error').mockReturnValue({ close: vi.fn() })
  })

  it('names the note in the confirm dialog and deletes it when unchanged', async () => {
    const store = useNotesStore()
    store.selectedNote = noteA
    vi.mocked(ElMessageBox.confirm).mockResolvedValue('confirm' as never)
    vi.mocked(deleteNoteApi).mockResolvedValue({ deleted: true })
    const wrapper = mountView()
    await flushPromises()

    emitDelete(wrapper, { noteId: noteA.noteId, version: noteA.version })
    await flushPromises()

    expect(ElMessageBox.confirm).toHaveBeenCalledWith(
      '确定删除笔记「极限」？',
      '删除笔记',
      expect.objectContaining({ type: 'warning' }),
    )
    expect(deleteNoteApi).toHaveBeenCalledWith('n1', 3)
    expect(ElMessage.success).toHaveBeenCalledWith('笔记已删除')
    expect(store.selectedNote).toBeNull()
  })

  it('does not delete when the selection changed while the confirm dialog was open', async () => {
    const store = useNotesStore()
    store.selectedNote = noteA
    let resolveConfirm!: (value: unknown) => void
    vi.mocked(ElMessageBox.confirm).mockReturnValue(
      new Promise((resolve) => {
        resolveConfirm = resolve
      }) as never,
    )
    const wrapper = mountView()
    await flushPromises()

    emitDelete(wrapper, { noteId: noteA.noteId, version: noteA.version })
    await nextTick()

    // An in-flight openNote resolves while the modal is still open.
    store.selectedNote = noteB
    resolveConfirm('confirm')
    await flushPromises()

    expect(deleteNoteApi).not.toHaveBeenCalled()
    expect(ElMessage.warning).toHaveBeenCalledWith('当前笔记已切换，已取消删除')
    expect(store.selectedNote).toEqual(noteB)
  })

  it('does not delete when the note version changed while the dialog was open', async () => {
    const store = useNotesStore()
    store.selectedNote = noteA
    let resolveConfirm!: (value: unknown) => void
    vi.mocked(ElMessageBox.confirm).mockReturnValue(
      new Promise((resolve) => {
        resolveConfirm = resolve
      }) as never,
    )
    const wrapper = mountView()
    await flushPromises()

    emitDelete(wrapper, { noteId: noteA.noteId, version: noteA.version })
    await nextTick()

    store.selectedNote = { ...noteA, version: 4 }
    resolveConfirm('confirm')
    await flushPromises()

    expect(deleteNoteApi).not.toHaveBeenCalled()
    expect(ElMessage.warning).toHaveBeenCalledWith('笔记已更新，请重新确认删除')
  })
})

describe('NotesView unsaved changes guard', () => {
  beforeEach(() => {
    vi.restoreAllMocks()
    vi.clearAllMocks()
    pinia = createPinia()
    setActivePinia(pinia)
    vi.mocked(listFolders).mockResolvedValue({ items: [] })
    vi.mocked(listTags).mockResolvedValue({ items: [] })
    vi.mocked(listNotes).mockResolvedValue({ items: [], total: 0, page: 1 })
    vi.spyOn(ElMessageBox, 'confirm')
    vi.spyOn(ElMessage, 'success').mockReturnValue({ close: vi.fn() })
    vi.spyOn(ElMessage, 'error').mockReturnValue({ close: vi.fn() })
  })

  it('asks before switching notes when the editor is dirty and opens on confirm', async () => {
    const store = useNotesStore()
    store.selectedNote = noteA
    const openNote = vi.spyOn(store, 'openNote').mockResolvedValue(noteB)
    vi.mocked(ElMessageBox.confirm).mockResolvedValue('confirm' as never)
    const wrapper = mountView()
    await flushPromises()

    emitDirty(wrapper, true)
    emitSelectNote(wrapper, 'n2')
    await flushPromises()

    expect(ElMessageBox.confirm).toHaveBeenCalledWith(
      '当前笔记有未保存修改，确定切换？',
      '未保存的修改',
      expect.objectContaining({ type: 'warning' }),
    )
    expect(openNote).toHaveBeenCalledWith('n2')
  })

  it('does not switch notes when the dirty confirmation is cancelled', async () => {
    const store = useNotesStore()
    store.selectedNote = noteA
    const openNote = vi.spyOn(store, 'openNote').mockResolvedValue(noteB)
    vi.mocked(ElMessageBox.confirm).mockRejectedValue(new Error('cancel'))
    const wrapper = mountView()
    await flushPromises()

    emitDirty(wrapper, true)
    emitSelectNote(wrapper, 'n2')
    await flushPromises()

    expect(ElMessageBox.confirm).toHaveBeenCalled()
    expect(openNote).not.toHaveBeenCalled()
  })

  it('switches notes without prompting when the editor is clean', async () => {
    const store = useNotesStore()
    store.selectedNote = noteA
    const openNote = vi.spyOn(store, 'openNote').mockResolvedValue(noteB)
    const wrapper = mountView()
    await flushPromises()

    emitSelectNote(wrapper, 'n2')
    await flushPromises()

    expect(ElMessageBox.confirm).not.toHaveBeenCalled()
    expect(openNote).toHaveBeenCalledWith('n2')
  })

  it('asks before creating a note when the editor is dirty and creates on confirm', async () => {
    const store = useNotesStore()
    store.selectedNote = noteA
    const createNote = vi.spyOn(store, 'createNote').mockResolvedValue(noteB)
    vi.mocked(ElMessageBox.confirm).mockResolvedValue('confirm' as never)
    const wrapper = mountView()
    await flushPromises()

    emitDirty(wrapper, true)
    emitNewNote(wrapper)
    await flushPromises()

    expect(ElMessageBox.confirm).toHaveBeenCalledWith(
      '当前笔记有未保存修改，确定新建？',
      '未保存的修改',
      expect.objectContaining({ type: 'warning' }),
    )
    expect(createNote).toHaveBeenCalled()
  })

  it('does not create a note when the dirty confirmation is cancelled', async () => {
    const store = useNotesStore()
    store.selectedNote = noteA
    const createNote = vi.spyOn(store, 'createNote').mockResolvedValue(noteB)
    vi.mocked(ElMessageBox.confirm).mockRejectedValue(new Error('cancel'))
    const wrapper = mountView()
    await flushPromises()

    emitDirty(wrapper, true)
    emitNewNote(wrapper)
    await flushPromises()

    expect(ElMessageBox.confirm).toHaveBeenCalled()
    expect(createNote).not.toHaveBeenCalled()
  })
})
