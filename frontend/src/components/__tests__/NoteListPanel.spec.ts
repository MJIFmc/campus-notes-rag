import { mount } from '@vue/test-utils'
import { describe, expect, it } from 'vitest'
import ElementPlus, { ElInput, ElPagination } from 'element-plus'
import NoteListPanel from '@/components/NoteListPanel.vue'
import type { NoteSummary } from '@/api/notes'

const noteList: NoteSummary[] = [
  { noteId: 'n1', title: '极限', folderId: null, updatedAt: '2026-11-26T10:00:00', version: 1 },
  { noteId: 'n2', title: '积分', folderId: null, updatedAt: '2026-11-25T09:30:00', version: 2 },
]

interface PanelProps {
  notes: NoteSummary[]
  total: number
  page: number
  pageSize: number
  keyword: string
  selectedNoteId: string | null
  loading: boolean
}

const baseProps: PanelProps = {
  notes: noteList,
  total: noteList.length,
  page: 1,
  pageSize: 20,
  keyword: '',
  selectedNoteId: null,
  loading: false,
}

function mountPanel(overrides: Partial<PanelProps> = {}) {
  return mount(NoteListPanel, {
    props: { ...baseProps, ...overrides },
    global: { plugins: [ElementPlus] },
  })
}

function findButtonByText(wrapper: ReturnType<typeof mountPanel>, text: string) {
  const button = wrapper.findAll('button').find((item) => item.text().includes(text))
  if (!button) throw new Error(`button ${text} not found`)
  return button
}

function expectedTime(value: string) {
  return new Date(value).toLocaleString('zh-CN', { hour12: false })
}

describe('NoteListPanel', () => {
  it('renders note titles and formatted update times', () => {
    const wrapper = mountPanel()
    const items = wrapper.findAll('.note-list-item')

    expect(items).toHaveLength(2)
    expect(items[0]?.text()).toContain('极限')
    expect(items[0]?.text()).toContain(expectedTime('2026-11-26T10:00:00'))
    expect(items[1]?.text()).toContain('积分')
    expect(items[1]?.text()).toContain(expectedTime('2026-11-25T09:30:00'))
  })

  it('keeps the raw value when updatedAt is not a valid date', () => {
    const wrapper = mountPanel({
      notes: [{ noteId: 'n3', title: '草稿', folderId: null, updatedAt: 'not-a-date', version: 1 }],
      total: 1,
    })

    expect(wrapper.find('.note-list-item').text()).toContain('not-a-date')
  })

  it('shows the empty state when there are no notes', () => {
    const wrapper = mountPanel({ notes: [], total: 0 })

    expect(wrapper.findAll('.note-list-item')).toHaveLength(0)
    expect(wrapper.find('.note-list-empty').text()).toContain('暂无笔记')
  })

  it('highlights the selected note', () => {
    const wrapper = mountPanel({ selectedNoteId: 'n2' })
    const items = wrapper.findAll('.note-list-item')

    expect(items[0]?.classes()).not.toContain('is-selected')
    expect(items[1]?.classes()).toContain('is-selected')
  })

  it('emits select-note with the note id when an item is clicked', async () => {
    const wrapper = mountPanel()

    await wrapper.findAll('.note-list-item')[1]?.trigger('click')

    expect(wrapper.emitted('select-note')).toEqual([['n2']])
  })

  it('shows the loading indicator while loading', () => {
    const wrapper = mountPanel({ loading: true })

    expect(wrapper.find('.note-list').classes()).toContain('el-loading-parent--relative')
  })

  it('prefills the search input from the keyword prop and syncs later changes', async () => {
    const wrapper = mountPanel({ keyword: '极限' })
    const input = wrapper.find('input')

    expect((input.element as HTMLInputElement).value).toBe('极限')

    await wrapper.setProps({ keyword: '积分' })

    expect((wrapper.find('input').element as HTMLInputElement).value).toBe('积分')
  })

  it('emits search when Enter is pressed in the search input', async () => {
    const wrapper = mountPanel()
    const input = wrapper.find('input')

    await input.setValue('极限')
    await input.trigger('keyup.enter')

    expect(wrapper.emitted('search')).toEqual([['极限']])
  })

  it('emits search when the search button is clicked', async () => {
    const wrapper = mountPanel()

    await wrapper.find('input').setValue('积分')
    await findButtonByText(wrapper, '搜索').trigger('click')

    expect(wrapper.emitted('search')).toEqual([['积分']])
  })

  it('emits search with an empty keyword when the input is cleared', async () => {
    const wrapper = mountPanel({ keyword: '极限' })

    await wrapper.findComponent(ElInput).vm.$emit('clear')

    expect((wrapper.find('input').element as HTMLInputElement).value).toBe('')
    expect(wrapper.emitted('search')).toEqual([['']])
  })

  it('emits new-note when the new note button is clicked', async () => {
    const wrapper = mountPanel()

    await findButtonByText(wrapper, '新建笔记').trigger('click')

    expect(wrapper.emitted('new-note')).toHaveLength(1)
  })

  it('renders pagination and emits page-change when the page changes', async () => {
    const wrapper = mountPanel({ total: 45, page: 2 })
    const pagination = wrapper.findComponent(ElPagination)

    expect(pagination.exists()).toBe(true)
    expect(pagination.props('total')).toBe(45)
    expect(pagination.props('pageSize')).toBe(20)
    expect(pagination.props('currentPage')).toBe(2)
    expect(pagination.props('layout')).toBe('prev, pager, next')
    expect(pagination.props('size')).toBe('small')

    pagination.vm.$emit('current-change', 3)
    await wrapper.vm.$nextTick()

    expect(wrapper.emitted('page-change')).toEqual([[3]])
  })

  it('hides pagination when everything fits on one page', () => {
    const wrapper = mountPanel({ total: 20, pageSize: 20 })

    expect(wrapper.findComponent(ElPagination).exists()).toBe(false)
  })
})
