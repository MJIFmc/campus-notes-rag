import type { Folder, NoteSummary } from '@/api/notes'

export interface NoteTreeNode {
  key: string
  kind: 'folder' | 'note'
  label: string
  folderId?: string | null
  noteId?: string
  updatedAt?: string
  children?: NoteTreeNode[]
}

function compareFolders(a: NoteTreeNode, b: NoteTreeNode): number {
  return a.label.localeCompare(b.label, 'zh-CN')
}

function sortChildren(node: NoteTreeNode): void {
  const children = node.children
  if (!children) return

  const folderNodes = children.filter((child) => child.kind === 'folder')
  const noteNodes = children.filter((child) => child.kind === 'note')
  folderNodes.sort(compareFolders)
  children.splice(0, children.length, ...folderNodes, ...noteNodes)
  folderNodes.forEach(sortChildren)
}

/**
 * Removes folder descendants that have no notes anywhere in their subtree and
 * reports whether any notes remain under the given node.
 */
function pruneEmptyFolders(node: NoteTreeNode): boolean {
  const children = node.children
  if (!children) return false

  for (let index = children.length - 1; index >= 0; index -= 1) {
    const child = children[index]
    if (child && child.kind === 'folder' && !pruneEmptyFolders(child)) {
      children.splice(index, 1)
    }
  }

  return children.length > 0
}

export function buildNoteTree(
  folders: Folder[],
  notes: NoteSummary[],
  filtersActive: boolean,
): NoteTreeNode[] {
  const folderNodes = new Map<string, NoteTreeNode>()
  for (const folder of folders) {
    folderNodes.set(folder.folderId, {
      key: `folder:${folder.folderId}`,
      kind: 'folder',
      label: folder.name,
      folderId: folder.folderId,
      children: [],
    })
  }

  const rootFolders: NoteTreeNode[] = []
  for (const folder of folders) {
    const node = folderNodes.get(folder.folderId)
    if (!node) continue
    const parent = folder.parentId === null ? undefined : folderNodes.get(folder.parentId)
    if (parent?.children) {
      parent.children.push(node)
    } else {
      rootFolders.push(node)
    }
  }

  const rootNotes: NoteTreeNode[] = []
  for (const note of notes) {
    const node: NoteTreeNode = {
      key: `note:${note.noteId}`,
      kind: 'note',
      label: note.title,
      folderId: note.folderId,
      noteId: note.noteId,
      updatedAt: note.updatedAt,
    }
    const parent = note.folderId === null ? undefined : folderNodes.get(note.folderId)
    if (parent?.children) {
      parent.children.push(node)
    } else {
      rootNotes.push(node)
    }
  }

  rootFolders.sort(compareFolders)
  rootFolders.forEach(sortChildren)

  if (filtersActive) {
    for (let index = rootFolders.length - 1; index >= 0; index -= 1) {
      const folder = rootFolders[index]
      if (folder && !pruneEmptyFolders(folder)) {
        rootFolders.splice(index, 1)
      }
    }
  }

  return [...rootFolders, ...rootNotes]
}
