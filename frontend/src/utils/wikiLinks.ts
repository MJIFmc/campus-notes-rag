import type MarkdownIt from 'markdown-it'
import type { Folder, NoteSummary } from '@/api/notes'

export interface WikiTarget {
  /** Folder path without surrounding slashes; null for a bare title. */
  folderPath: string | null
  title: string
}

export type WikiResolution =
  | { status: 'found'; note: NoteSummary }
  | { status: 'missing' }
  | { status: 'ambiguous'; title: string }

/**
 * Splits a wiki target at the last `/` into a folder path and title. A bare
 * title yields a null path; `[[/Title]]` yields the empty root path. This
 * mirrors the backend's `NoteLinkService.resolve` parsing.
 */
export function parseWikiTarget(target: string): WikiTarget {
  const slash = target.lastIndexOf('/')
  if (slash < 0) return { folderPath: null, title: target.trim() }
  return {
    folderPath: target.slice(0, slash).trim(),
    title: target.slice(slash + 1).trim(),
  }
}

/**
 * Builds folder ID → path (names joined by `/`, root is the empty string).
 * Unknown parents and cycles are treated as the root, matching the backend.
 */
export function buildFolderPathMap(folders: Folder[]): Map<string, string> {
  const byId = new Map(folders.map((folder) => [folder.folderId, folder]))
  const paths = new Map<string, string>()

  function resolvePath(folderId: string, visiting: Set<string>): string {
    const cached = paths.get(folderId)
    if (cached !== undefined) return cached
    const folder = byId.get(folderId)
    if (!folder || visiting.has(folderId)) return ''
    visiting.add(folderId)
    const parentPath = folder.parentId ? resolvePath(folder.parentId, visiting) : ''
    visiting.delete(folderId)
    const path = parentPath ? `${parentPath}/${folder.name}` : folder.name
    paths.set(folderId, path)
    return path
  }

  for (const folder of folders) resolvePath(folder.folderId, new Set())
  return paths
}

/**
 * Resolves a wiki target against notes already filtered by title (the caller
 * may fall back to an API lookup first). Folder-qualified targets must match
 * the folder path case-insensitively; bare titles prefer a unique note in the
 * source folder, matching the backend's link resolution.
 */
export function resolveWikiTarget(
  target: string,
  candidates: NoteSummary[],
  folders: Folder[],
  currentFolderId: string | null,
): WikiResolution {
  const { folderPath, title } = parseWikiTarget(target)
  if (!title) return { status: 'missing' }

  const matches = candidates.filter((note) => note.title === title)
  if (folderPath !== null) {
    const paths = buildFolderPathMap(folders)
    const wantedPath = folderPath.toLowerCase()
    const inFolder = matches.filter(
      (note) => (paths.get(note.folderId ?? '') ?? '').toLowerCase() === wantedPath,
    )
    if (inFolder.length === 0) return { status: 'missing' }
    if (inFolder.length === 1) return { status: 'found', note: inFolder[0]! }
    return { status: 'ambiguous', title }
  }

  if (matches.length === 0) return { status: 'missing' }
  if (matches.length === 1) return { status: 'found', note: matches[0]! }
  const sameFolder = matches.filter((note) => (note.folderId ?? null) === (currentFolderId ?? null))
  if (sameFolder.length === 1) return { status: 'found', note: sameFolder[0]! }
  return { status: 'ambiguous', title }
}

/**
 * Renders `[[target]]`, `[[target|alias]]` and `[[target#heading]]` as
 * anchors carrying the target title in a data attribute. The editor
 * intercepts clicks and resolves the title against the loaded notes.
 */
export function wikiLinksPlugin(md: MarkdownIt): void {
  md.inline.ruler.before('link', 'wiki_link', (state, silent) => {
    const start = state.pos
    const source = state.src
    if (source.charCodeAt(start) !== 0x5b || source.charCodeAt(start + 1) !== 0x5b) {
      return false
    }
    const end = source.indexOf(']]', start + 2)
    if (end < 0) return false

    const inner = source.slice(start + 2, end)
    if (!inner || inner.includes('\n') || inner.includes('[') || inner.includes(']')) {
      return false
    }

    const pipe = inner.indexOf('|')
    const rawTarget = pipe >= 0 ? inner.slice(0, pipe) : inner
    const rawLabel = pipe >= 0 ? inner.slice(pipe + 1) : inner
    const withoutAnchor = (value: string) => {
      const hash = value.indexOf('#')
      return hash >= 0 ? value.slice(0, hash) : value
    }
    const targetPart = withoutAnchor(rawTarget).trim()
    const labelPart = withoutAnchor(rawLabel).trim()
    if (!targetPart || !labelPart) return false

    if (!silent) {
      const token = state.push('wiki_link', 'a', 0)
      token.content = labelPart
      token.attrs = [
        ['href', '#'],
        ['class', 'wiki-link'],
        ['data-wiki-title', targetPart],
      ]
    }
    state.pos = end + 2
    return true
  })

  md.renderer.rules.wiki_link = (tokens, idx) => {
    const token = tokens[idx]
    if (!token) return ''
    const target = md.utils.escapeHtml(token.attrGet('data-wiki-title') ?? '')
    return `<a href="#" class="wiki-link" data-wiki-title="${target}">${md.utils.escapeHtml(token.content)}</a>`
  }
}
