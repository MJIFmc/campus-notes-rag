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
}))

const noteA: NoteDetail = {
  noteId: 'n1',
  title: '极限',
  contentMd: '# 极限',
  folderId: null,
  version: 3,
  indexStatus: 'PENDING',
  tags: [],
}
const noteB: NoteDetail = {
  noteId: 'n2',
  title: '积分',
  contentMd: '# 积分',
  folderId: null,
  version: 1,
  indexStatus: 'PENDING',
  tags: [],
}

const NoteEditorStub = defineComponent({
  name: 'NoteEditor',
  props: {
    note: { type: Object, default: null },
    folders: { type: Array, default: () => [] },
    tags: { type: Array, default: () => [] },
    saving: { type: Boolean, default: false },
  },
  emits: ['save', 'delete', 'dirty-change'],
  render: () => h('div', { class: 'note-editor-stub' }),
})

const NoteListPanelStub = defineComponent({
  name: 'NoteListPanel',
  props: {
    notes: { type: Array, default: () => [] },
    total: { type: Number, default: 0 },
    page: { type: Number, default: 1 },
    pageSize: { type: Number, default: 20 },
    keyword: { type: String, default: '' },
    selectedNoteId: { type: String, default: null },
    loading: { type: Boolean, default: false },
  },
  emits: ['search', 'new-note', 'select-note', 'page-change'],
  render: () => h('div', { class: 'note-list-panel-stub' }),
})

let pinia: Pinia

function mountView() {
  return mount(NotesView, {
    global: {
      plugins: [pinia],
      stubs: {
        FolderSidebar: true,
        NoteListPanel: NoteListPanelStub,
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

function emitSelectNote(wrapper: ReturnType<typeof mountView>, noteId: string) {
  wrapper.findComponent(NoteListPanelStub).vm.$emit('select-note', noteId)
}

function emitNewNote(wrapper: ReturnType<typeof mountView>) {
  wrapper.findComponent(NoteListPanelStub).vm.$emit('new-note')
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
