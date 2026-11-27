import { describe, expect, it } from 'vitest'
import type { Folder, NoteSummary } from '@/api/notes'
import { buildNoteTree, type NoteTreeNode } from '@/utils/noteTree'

const folders: Folder[] = [
  { folderId: 'f2', parentId: null, name: '英语' },
  { folderId: 'f1', parentId: null, name: '高数' },
  { folderId: 'f3', parentId: 'f1', name: '极限' },
]
const notes: NoteSummary[] = [
  { noteId: 'n1', title: '极限笔记', folderId: 'f3', updatedAt: '2026-11-26T10:00:00', version: 1 },
  { noteId: 'n2', title: '高数笔记', folderId: 'f1', updatedAt: '2026-11-25T10:00:00', version: 1 },
  { noteId: 'n3', title: '根笔记', folderId: null, updatedAt: '2026-11-24T10:00:00', version: 1 },
]

function labels(nodes: NoteTreeNode[]): string[] {
  return nodes.map((node) => node.label)
}

describe('buildNoteTree', () => {
  it('sorts root folders by name and appends root notes in incoming order', () => {
    const tree = buildNoteTree(folders, notes, false)

    expect(labels(tree)).toEqual(['高数', '英语', '根笔记'])
    expect(tree[2]).toMatchObject({
      key: 'note:n3',
      kind: 'note',
      label: '根笔记',
      folderId: null,
      noteId: 'n3',
      updatedAt: '2026-11-24T10:00:00',
    })
  })

  it('nests notes under folders and puts child folders before notes', () => {
    const tree = buildNoteTree(folders, notes, false)
    const math = tree[0]

    expect(math).toMatchObject({ key: 'folder:f1', kind: 'folder', label: '高数', folderId: 'f1' })
    expect(labels(math?.children ?? [])).toEqual(['极限', '高数笔记'])
    expect(labels(math?.children?.[0]?.children ?? [])).toEqual(['极限笔记'])
  })

  it('builds stable keys and kinds for folders and notes', () => {
    const tree = buildNoteTree(folders, notes, false)
    const limitFolder = tree[0]?.children?.[0]
    const limitNote = limitFolder?.children?.[0]

    expect(limitFolder).toMatchObject({
      key: 'folder:f3',
      kind: 'folder',
      label: '极限',
      folderId: 'f3',
    })
    expect(limitNote).toEqual({
      key: 'note:n1',
      kind: 'note',
      label: '极限笔记',
      folderId: 'f3',
      noteId: 'n1',
      updatedAt: '2026-11-26T10:00:00',
    })
    expect(tree[2]).toMatchObject({ key: 'note:n3', kind: 'note' })
  })

  it('prunes folders without notes when filters are active', () => {
    const tree = buildNoteTree(folders, notes, true)

    expect(labels(tree)).toEqual(['高数', '根笔记'])
    expect(labels(tree[0]?.children ?? [])).toEqual(['极限', '高数笔记'])
    expect(labels(tree[0]?.children?.[0]?.children ?? [])).toEqual(['极限笔记'])
  })

  it('prunes nested folders whose subtree has no notes when filters are active', () => {
    const tree = buildNoteTree(
      [...folders, { folderId: 'f4', parentId: 'f1', name: '概率' }],
      notes,
      true,
    )

    expect(labels(tree[0]?.children ?? [])).toEqual(['极限', '高数笔记'])
  })

  it('keeps empty folders when filters are inactive', () => {
    const tree = buildNoteTree(folders, notes, false)
    const english = tree.find((node) => node.label === '英语')

    expect(english).toEqual({
      key: 'folder:f2',
      kind: 'folder',
      label: '英语',
      folderId: 'f2',
      children: [],
    })
  })

  it('falls back to the root list when a note folder is unknown', () => {
    const orphan: NoteSummary = {
      noteId: 'n4',
      title: '孤儿笔记',
      folderId: 'missing',
      updatedAt: '2026-11-27T10:00:00',
      version: 1,
    }

    const tree = buildNoteTree(folders, [...notes, orphan], false)

    expect(labels(tree)).toEqual(['高数', '英语', '根笔记', '孤儿笔记'])
  })
})
