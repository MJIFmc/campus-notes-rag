import { mount } from '@vue/test-utils'
import { describe, expect, it } from 'vitest'
import ElementPlus, { ElTree } from 'element-plus'
import FolderSidebar from '@/components/FolderSidebar.vue'
import type { Folder, Tag } from '@/api/notes'

const folders: Folder[] = [
  { folderId: 'f1', parentId: null, name: '高数' },
  { folderId: 'f2', parentId: 'f1', name: '极限' },
  { folderId: 'f3', parentId: null, name: '英语' },
]
const tags: Tag[] = [
  { tagId: 't1', name: 'Java' },
  { tagId: 't2', name: '算法' },
]

interface SidebarProps {
  folders: Folder[]
  tags: Tag[]
  selectedFolderId: string | null
  selectedTagId: string | null
  username: string
  role: string
}

const baseProps: SidebarProps = {
  folders,
  tags,
  selectedFolderId: null,
  selectedTagId: null,
  username: 'alice',
  role: 'STUDENT',
}

function mountSidebar(overrides: Partial<SidebarProps> = {}) {
  return mount(FolderSidebar, {
    props: { ...baseProps, ...overrides },
    global: { plugins: [ElementPlus], stubs: { RouterLink: true, transition: false } },
  })
}

function findButtonByText(wrapper: ReturnType<typeof mountSidebar>, text: string) {
  const button = wrapper.findAll('button').find((item) => item.text().includes(text))
  if (!button) throw new Error(`button ${text} not found`)
  return button
}

describe('FolderSidebar', () => {
  it('renders the app title, current user, role, folders and tags', () => {
    const wrapper = mountSidebar()

    expect(wrapper.text()).toContain('校园笔记')
    expect(wrapper.text()).toContain('alice')
    expect(wrapper.text()).toContain('STUDENT')
    for (const folder of folders) expect(wrapper.text()).toContain(folder.name)
    for (const tag of tags) expect(wrapper.text()).toContain(tag.name)
  })

  it('builds a nested tree from the flat folder list', () => {
    const wrapper = mountSidebar()
    const tree = wrapper.findComponent(ElTree)

    expect(tree.props('nodeKey')).toBe('folderId')
    expect(tree.props('props')).toEqual({ label: 'name', children: 'children' })

    const data = tree.props('data') as Array<Folder & { children: Folder[] }>
    expect(data.map((node) => node.folderId).sort()).toEqual(['f1', 'f3'])
    const math = data.find((node) => node.folderId === 'f1')
    expect(math?.children.map((node) => node.folderId)).toEqual(['f2'])
  })

  it('highlights the selected folder as the current tree node', () => {
    const wrapper = mountSidebar({ selectedFolderId: 'f2' })

    expect(wrapper.findComponent(ElTree).props('currentNodeKey')).toBe('f2')
  })

  it('emits select-folder when a tree node is clicked', async () => {
    const wrapper = mountSidebar()
    const node = wrapper.findAll('.el-tree-node__content').find((item) => item.text() === '英语')
    if (!node) throw new Error('英语 tree node not found')

    await node.trigger('click')

    expect(wrapper.emitted('select-folder')).toEqual([['f3']])
  })

  it('emits select-all when 全部笔记 is clicked and marks it selected by default', async () => {
    const wrapper = mountSidebar()
    const allNotes = findButtonByText(wrapper, '全部笔记')

    expect(allNotes.classes()).toContain('is-selected')

    await allNotes.trigger('click')

    expect(wrapper.emitted('select-all')).toHaveLength(1)
  })

  it('does not mark 全部笔记 as selected while a filter is active', () => {
    const wrapper = mountSidebar({ selectedTagId: 't1' })

    expect(findButtonByText(wrapper, '全部笔记').classes()).not.toContain('is-selected')
  })

  it('emits select-tag when a tag is clicked and highlights the selected tag', async () => {
    const wrapper = mountSidebar({ selectedTagId: 't2' })
    const tagElements = wrapper.findAll('.sidebar-tag')
    const java = tagElements.find((item) => item.text() === 'Java')
    const algorithm = tagElements.find((item) => item.text() === '算法')
    if (!java || !algorithm) throw new Error('tag elements not found')

    expect(algorithm.classes()).toContain('is-selected')
    expect(java.classes()).not.toContain('is-selected')

    await java.trigger('click')

    expect(wrapper.emitted('select-tag')).toEqual([['t1']])
  })

  it('emits create-folder with null at the root', async () => {
    const wrapper = mountSidebar()

    await wrapper.find('button[aria-label="新建文件夹"]').trigger('click')

    expect(wrapper.emitted('create-folder')).toEqual([[null]])
  })

  it('emits create-folder with the selected folder as parent', async () => {
    const wrapper = mountSidebar({ selectedFolderId: 'f2' })

    await wrapper.find('button[aria-label="新建文件夹"]').trigger('click')

    expect(wrapper.emitted('create-folder')).toEqual([['f2']])
  })

  it('emits create-tag when the add-tag button is clicked', async () => {
    const wrapper = mountSidebar()

    await wrapper.find('button[aria-label="新建标签"]').trigger('click')

    expect(wrapper.emitted('create-tag')).toHaveLength(1)
  })

  it('emits logout when the logout button is clicked', async () => {
    const wrapper = mountSidebar()

    await findButtonByText(wrapper, '退出登录').trigger('click')

    expect(wrapper.emitted('logout')).toHaveLength(1)
  })
})
