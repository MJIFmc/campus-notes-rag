import { describe, expect, it } from 'vitest'
import MarkdownIt from 'markdown-it'
import {
  buildFolderPathMap,
  parseWikiTarget,
  resolveWikiTarget,
  wikiLinksPlugin,
} from '@/utils/wikiLinks'
import type { Folder, NoteSummary } from '@/api/notes'

function render(source: string): string {
  return new MarkdownIt().use(wikiLinksPlugin).render(source)
}

describe('wikiLinksPlugin', () => {
  it('renders a wiki link with the target title as a data attribute', () => {
    const html = render('[[示例笔记]]')

    expect(html).toContain('class="wiki-link"')
    expect(html).toContain('data-wiki-title="示例笔记"')
    expect(html).toContain('>示例笔记</a>')
  })

  it('supports aliases and heading anchors', () => {
    expect(render('[[目标|别名]]')).toContain('data-wiki-title="目标"')
    expect(render('[[目标|别名]]')).toContain('>别名</a>')
    expect(render('[[目标#小节]]')).toContain('data-wiki-title="目标"')
    expect(render('[[目标#小节]]')).toContain('>目标</a>')
  })

  it('does not transform code spans or fenced code', () => {
    const html = render('`[[行内]]`\n\n```\n[[围栏]]\n```\n\n[[正文]]')

    expect(html).not.toContain('data-wiki-title="行内"')
    expect(html).not.toContain('data-wiki-title="围栏"')
    expect(html).toContain('data-wiki-title="正文"')
  })

  it('leaves malformed links as text', () => {
    const html = render('[[]] [[  ]] [[未闭合')
    expect(html).not.toContain('class="wiki-link"')
  })
})

function note(noteId: string, title: string, folderId: string | null): NoteSummary {
  return { noteId, title, folderId, updatedAt: '2026-11-30T10:00:00', version: 1 }
}

const folders: Folder[] = [
  { folderId: 'f1', parentId: null, name: '高数' },
  { folderId: 'f2', parentId: 'f1', name: '极限' },
  { folderId: 'f3', parentId: null, name: '积分' },
]

const notes = [
  note('n1', '极限', 'f1'),
  note('n2', '极限', 'f2'),
  note('n3', '极限', null),
  note('n4', '积分', 'f3'),
]

describe('parseWikiTarget', () => {
  it('keeps bare titles as-is', () => {
    expect(parseWikiTarget('极限')).toEqual({ folderPath: null, title: '极限' })
  })

  it('splits folder-qualified targets at the last slash', () => {
    expect(parseWikiTarget('高数/极限')).toEqual({ folderPath: '高数', title: '极限' })
    expect(parseWikiTarget('高数/极限/定理')).toEqual({
      folderPath: '高数/极限',
      title: '定理',
    })
  })

  it('treats a leading slash as the root folder', () => {
    expect(parseWikiTarget('/极限')).toEqual({ folderPath: '', title: '极限' })
    expect(parseWikiTarget('高数/')).toEqual({ folderPath: '高数', title: '' })
  })
})

describe('buildFolderPathMap', () => {
  it('joins nested folder names with slashes and maps root-less notes elsewhere', () => {
    const paths = buildFolderPathMap(folders)

    expect(paths.get('f1')).toBe('高数')
    expect(paths.get('f2')).toBe('高数/极限')
    expect(paths.get('f3')).toBe('积分')
  })
})

describe('resolveWikiTarget', () => {
  it('opens the note in the folder named by a folder-qualified link', () => {
    expect(resolveWikiTarget('高数/极限', notes, folders, null)).toEqual({
      status: 'found',
      note: notes[0],
    })
    expect(resolveWikiTarget('高数/极限/极限', notes, folders, null)).toEqual({
      status: 'found',
      note: notes[1],
    })
  })

  it('resolves the root path to a note outside any folder', () => {
    expect(resolveWikiTarget('/极限', notes, folders, null)).toEqual({
      status: 'found',
      note: notes[2],
    })
  })

  it('matches folder paths case-insensitively like the backend', () => {
    const englishFolders: Folder[] = [{ folderId: 'f9', parentId: null, name: 'Math' }]
    const englishNotes = [note('n9', 'Integral', 'f9')]

    expect(resolveWikiTarget('math/Integral', englishNotes, englishFolders, null)).toEqual({
      status: 'found',
      note: englishNotes[0],
    })
  })

  it('reports a missing note when the folder path does not match', () => {
    expect(resolveWikiTarget('积分/极限', notes, folders, null)).toEqual({ status: 'missing' })
    expect(resolveWikiTarget('高数/', notes, folders, null)).toEqual({ status: 'missing' })
  })

  it('reports ambiguity when one folder path holds several matching titles', () => {
    const duplicateFolders: Folder[] = [
      { folderId: 'a1', parentId: null, name: 'A' },
      { folderId: 'a2', parentId: null, name: 'A' },
    ]
    const duplicateNotes = [note('d1', '定理', 'a1'), note('d2', '定理', 'a2')]

    expect(resolveWikiTarget('A/定理', duplicateNotes, duplicateFolders, null)).toEqual({
      status: 'ambiguous',
      title: '定理',
    })
  })

  it('prefers the same folder for bare duplicate titles', () => {
    expect(resolveWikiTarget('极限', notes, folders, 'f2')).toEqual({
      status: 'found',
      note: notes[1],
    })
    // A null source folder is the root, so the root note wins.
    expect(resolveWikiTarget('极限', notes, folders, null)).toEqual({
      status: 'found',
      note: notes[2],
    })
  })

  it('reports ambiguity for bare titles duplicated across folders', () => {
    expect(resolveWikiTarget('极限', notes, folders, 'f3')).toEqual({
      status: 'ambiguous',
      title: '极限',
    })
  })

  it('reports a missing note when no candidate shares the title', () => {
    expect(resolveWikiTarget('不存在', notes, folders, null)).toEqual({ status: 'missing' })
  })
})
