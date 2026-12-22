import { flushPromises, mount } from '@vue/test-utils'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import ElementPlus from 'element-plus'
import FilesView from '@/views/FilesView.vue'
import type { FileAsset } from '@/api/files'

const { listFiles, uploadFile, deleteFile, reorderFiles, downloadFile } = vi.hoisted(() => ({
  listFiles: vi.fn(),
  uploadFile: vi.fn(),
  deleteFile: vi.fn(),
  reorderFiles: vi.fn(),
  downloadFile: vi.fn(),
}))

vi.mock('@/api/files', async () => {
  const actual = await vi.importActual<typeof import('@/api/files')>('@/api/files')
  return {
    ...actual,
    listFiles,
    uploadFile,
    deleteFile,
    reorderFiles,
    downloadFile,
  }
})

vi.mock('vue-router', () => ({
  useRouter: () => ({ push: vi.fn() }),
}))

const files: FileAsset[] = [
  {
    fileId: '1',
    name: 'a.pdf',
    contentType: 'application/pdf',
    size: 1024,
    createdAt: '2026-12-01T10:00:00',
  },
  {
    fileId: '2',
    name: 'b.md',
    contentType: 'text/markdown',
    size: 2048,
    createdAt: '2026-12-02T10:00:00',
  },
  {
    fileId: '3',
    name: 'c.png',
    contentType: 'image/png',
    size: 4096,
    createdAt: '2026-12-03T10:00:00',
  },
]

function mountView() {
  return mount(FilesView, {
    global: {
      plugins: [ElementPlus],
      stubs: {
        AppLayout: { template: '<div><slot /></div>' },
      },
    },
  })
}

function rowIds(wrapper: ReturnType<typeof mountView>): string[] {
  return wrapper
    .findAll('li.file-row:not(.file-row-header)')
    .map((row) => row.find('.file-name-text').text())
}

describe('FilesView', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    listFiles.mockResolvedValue({ items: files })
  })

  it('renders files in the server order', async () => {
    const wrapper = mountView()
    await flushPromises()

    expect(rowIds(wrapper)).toEqual(['a.pdf', 'b.md', 'c.png'])
    expect(wrapper.find('.sort-hint').exists()).toBe(true)
  })

  it('moves a file with the arrow button and persists the new order', async () => {
    reorderFiles.mockResolvedValue({
      items: [files[1], files[0], files[2]],
    })
    const wrapper = mountView()
    await flushPromises()

    await wrapper.find('button[aria-label="下移 a.pdf"]').trigger('click')
    await flushPromises()

    expect(reorderFiles).toHaveBeenCalledWith(['2', '1', '3'])
    expect(rowIds(wrapper)).toEqual(['b.md', 'a.pdf', 'c.png'])
  })

  it('rolls back the optimistic order when saving fails', async () => {
    reorderFiles.mockRejectedValue(new Error('网络错误'))
    const wrapper = mountView()
    await flushPromises()

    await wrapper.find('button[aria-label="下移 a.pdf"]').trigger('click')
    await flushPromises()

    expect(reorderFiles).toHaveBeenCalledWith(['2', '1', '3'])
    expect(rowIds(wrapper)).toEqual(['a.pdf', 'b.md', 'c.png'])
  })

  it('reorders by dragging a file onto another row', async () => {
    reorderFiles.mockResolvedValue({
      items: [files[1], files[0], files[2]],
    })
    const wrapper = mountView()
    await flushPromises()

    const rows = wrapper.findAll('li.file-row:not(.file-row-header)')
    const dataTransfer = {
      effectAllowed: 'none',
      dropEffect: 'none',
      setData: vi.fn(),
      getData: vi.fn(() => '1'),
    }
    await rows[0]!.find('.drag-handle').trigger('dragstart', { dataTransfer })
    await rows[2]!.trigger('dragover', { dataTransfer })
    expect(rows[2]!.classes()).toContain('is-drag-over')
    await rows[2]!.trigger('drop', { dataTransfer })
    await flushPromises()

    expect(reorderFiles).toHaveBeenCalledWith(['2', '1', '3'])
    expect(rowIds(wrapper)).toEqual(['b.md', 'a.pdf', 'c.png'])
  })

  it('disables reordering when there is only one file', async () => {
    listFiles.mockResolvedValue({ items: [files[0]] })
    const wrapper = mountView()
    await flushPromises()

    expect(wrapper.find('button[aria-label="上移 a.pdf"]').attributes('disabled')).toBeDefined()
    expect(wrapper.find('button[aria-label="下移 a.pdf"]').attributes('disabled')).toBeDefined()
    expect(wrapper.find('.sort-hint').exists()).toBe(false)
  })
})
