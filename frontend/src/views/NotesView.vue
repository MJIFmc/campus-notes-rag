<script setup lang="ts">
import { computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import FolderSidebar from '@/components/FolderSidebar.vue'
import { useAuthStore } from '@/stores/auth'
import { useNotesStore } from '@/stores/notes'

const auth = useAuthStore()
const notes = useNotesStore()
const router = useRouter()

const username = computed(() => auth.user?.username ?? '')
const role = computed(() => auth.user?.role ?? '')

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
  await runNotesAction(() => notes.loadWorkspace())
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
      <div class="panel-placeholder">
        <h2 class="placeholder-title">笔记列表</h2>
        <p class="placeholder-hint">笔记列表将在 Task 4 中实现。</p>
      </div>
    </section>

    <section class="note-editor-panel">
      <div class="panel-placeholder">
        <p class="placeholder-hint">选择或新建笔记</p>
      </div>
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
  overflow-y: auto;
  background: var(--el-bg-color, #fff);
  border-right: 1px solid var(--el-border-color-lighter);
}

.note-editor-panel {
  display: flex;
  flex: 1 1 auto;
  min-width: 0;
  background: var(--el-bg-color, #fff);
}

.panel-placeholder {
  display: flex;
  flex: 1;
  flex-direction: column;
  gap: 8px;
  align-items: center;
  justify-content: center;
  padding: 24px;
  color: var(--el-text-color-secondary);
}

.placeholder-title {
  margin: 0;
  font-size: 16px;
  font-weight: 600;
  color: var(--el-text-color-primary);
}

.placeholder-hint {
  margin: 0;
  font-size: 13px;
}
</style>
