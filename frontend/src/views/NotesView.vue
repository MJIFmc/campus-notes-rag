<script setup lang="ts">
import '@/utils/markdownConfig'
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import FolderSidebar from '@/components/FolderSidebar.vue'
import NoteEditor from '@/components/NoteEditor.vue'
import NoteListPanel from '@/components/NoteListPanel.vue'
import { useAuthStore } from '@/stores/auth'
import { useNotesStore } from '@/stores/notes'

interface NoteSavePayload {
  title: string
  contentMd: string
  folderId: string | null
  tagIds: string[]
  version: number
}

interface NoteDeletePayload {
  noteId: string
  version: number
}

const auth = useAuthStore()
const notes = useNotesStore()
const router = useRouter()
const saving = ref(false)
const editorDirty = ref(false)

const username = computed(() => auth.user?.username ?? '')
const role = computed(() => auth.user?.role ?? '')
const selectedNoteId = computed(() => notes.selectedNote?.noteId ?? null)

function toMessage(error: unknown): string {
  return error instanceof Error ? error.message : '操作失败，请稍后重试'
}

async function runNotesAction(action: () => Promise<unknown>) {
  try {
    await action()
  } catch (error) {
    ElMessage.error(toMessage(error))
  }
}

async function promptName(title: string): Promise<string | null> {
  try {
    const { value } = await ElMessageBox.prompt('请输入名称', title, {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      inputPlaceholder: '1-50 个字符',
      inputValidator: (value) => {
        const length = value.trim().length
        return length >= 1 && length <= 50 ? true : '名称长度需为 1-50 个字符'
      },
    })
    return value.trim()
  } catch {
    return null
  }
}

async function handleSelectAll() {
  await runNotesAction(() => notes.selectAll())
}

async function handleSelectFolder(folderId: string) {
  await runNotesAction(() => notes.selectFolder(folderId))
}

async function handleSelectTag(tagId: string) {
  await runNotesAction(() => notes.selectTag(tagId))
}

async function handleSearch(keyword: string) {
  await runNotesAction(() => notes.setKeyword(keyword))
}

async function confirmDiscardDirty(action: '切换' | '新建'): Promise<boolean> {
  if (!editorDirty.value) return true
  try {
    await ElMessageBox.confirm(`当前笔记有未保存修改，确定${action}？`, '未保存的修改', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning',
    })
    return true
  } catch {
    return false
  }
}

async function handleNewNote() {
  if (!(await confirmDiscardDirty('新建'))) return
  await runNotesAction(() => notes.createNote())
}

async function handleSelectNote(noteId: string) {
  if (!(await confirmDiscardDirty('切换'))) return
  await runNotesAction(() => notes.openNote(noteId))
}

async function handlePageChange(page: number) {
  await runNotesAction(() => notes.setPage(page))
}

async function handleSave(payload: NoteSavePayload) {
  saving.value = true
  try {
    await notes.saveNote(payload)
    ElMessage.success('笔记已保存')
  } catch (error) {
    const message = toMessage(error)
    if (message.includes('版本冲突')) {
      ElMessage.warning('笔记已更新，正在重新加载')
      const noteId = notes.selectedNote?.noteId
      if (noteId) {
        try {
          await notes.openNote(noteId)
        } catch (reloadError) {
          ElMessage.error(toMessage(reloadError))
        }
      }
    } else {
      ElMessage.error(message)
    }
  } finally {
    saving.value = false
  }
}

async function handleDelete(payload: NoteDeletePayload) {
  const current = notes.selectedNote
  if (!current || current.noteId !== payload.noteId) return
  try {
    await ElMessageBox.confirm(`确定删除笔记「${current.title}」？`, '删除笔记', {
      confirmButtonText: '删除',
      cancelButtonText: '取消',
      type: 'warning',
    })
  } catch {
    return
  }
  // The selection can change while the dialog is open (an in-flight openNote
  // may resolve and replace it), so re-check right before deleting. There is
  // no await between this check and store.deleteNote reading the selection.
  const latest = notes.selectedNote
  if (!latest || latest.noteId !== payload.noteId) {
    ElMessage.warning('当前笔记已切换，已取消删除')
    return
  }
  if (latest.version !== payload.version) {
    ElMessage.warning('笔记已更新，请重新确认删除')
    return
  }
  saving.value = true
  try {
    await notes.deleteNote({ noteId: payload.noteId, version: payload.version })
    ElMessage.success('笔记已删除')
  } catch (error) {
    ElMessage.error(toMessage(error))
  } finally {
    saving.value = false
  }
}

async function handleCreateFolder(parentId: string | null) {
  const name = await promptName('新建文件夹')
  if (name === null) return
  try {
    // The store creates folders under its current folderId, so keep it in sync
    // with the sidebar selection before creating the child folder.
    if (notes.folderId !== parentId) await notes.selectFolder(parentId)
    await notes.createFolder(name)
    ElMessage.success('文件夹已创建')
  } catch (error) {
    ElMessage.error(toMessage(error))
  }
}

async function handleCreateTag() {
  const name = await promptName('新建标签')
  if (name === null) return
  try {
    await notes.createTag(name)
    ElMessage.success('标签已创建')
  } catch (error) {
    ElMessage.error(toMessage(error))
  }
}

async function handleLogout() {
  auth.logout()
  await router.push({ name: 'login' })
}

onMounted(async () => {
  await runNotesAction(async () => {
    await notes.loadWorkspace()
    const first = notes.notes[0]
    if (!notes.selectedNote && first) {
      await notes.openNote(first.noteId)
    }
  })
})
</script>

<template>
  <div class="notes-workspace">
    <FolderSidebar
      :folders="notes.folders"
      :tags="notes.tags"
      :selected-folder-id="notes.folderId"
      :selected-tag-id="notes.tagId"
      :username="username"
      :role="role"
      @select-all="handleSelectAll"
      @select-folder="handleSelectFolder"
      @select-tag="handleSelectTag"
      @create-folder="handleCreateFolder"
      @create-tag="handleCreateTag"
      @logout="handleLogout"
    />

    <section class="note-list-panel">
      <NoteListPanel
        :notes="notes.notes"
        :total="notes.total"
        :page="notes.page"
        :page-size="notes.pageSize"
        :keyword="notes.keyword"
        :selected-note-id="selectedNoteId"
        :loading="notes.loading"
        @search="handleSearch"
        @new-note="handleNewNote"
        @select-note="handleSelectNote"
        @page-change="handlePageChange"
      />
    </section>

    <section class="note-editor-panel">
      <NoteEditor
        :note="notes.selectedNote"
        :folders="notes.folders"
        :tags="notes.tags"
        :saving="saving"
        @save="handleSave"
        @delete="handleDelete"
        @dirty-change="editorDirty = $event"
      />
    </section>
  </div>
</template>

<style scoped>
.notes-workspace {
  display: flex;
  height: 100vh;
  overflow: hidden;
  background: var(--el-bg-color-page, #f5f7fa);
}

.note-list-panel {
  display: flex;
  flex: 0 0 300px;
  width: 300px;
  min-height: 0;
  overflow: hidden;
  background: var(--el-bg-color, #fff);
  border-right: 1px solid var(--el-border-color-lighter);
}

.note-editor-panel {
  display: flex;
  flex: 1 1 auto;
  min-width: 0;
  background: var(--el-bg-color, #fff);
}
</style>
