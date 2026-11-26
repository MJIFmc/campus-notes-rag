<script setup lang="ts">
import { computed } from 'vue'
import type { Folder, Tag } from '@/api/notes'

interface FolderNode extends Folder {
  children: FolderNode[]
}

const props = defineProps<{
  folders: Folder[]
  tags: Tag[]
  selectedFolderId: string | null
  selectedTagId: string | null
  username: string
  role: string
}>()

const emit = defineEmits<{
  'select-all': []
  'select-folder': [folderId: string]
  'select-tag': [tagId: string]
  'create-folder': [parentId: string | null]
  'create-tag': []
  logout: []
}>()

const treeProps = { label: 'name', children: 'children' } as const

const isAllSelected = computed(
  () => props.selectedFolderId === null && props.selectedTagId === null,
)

const currentFolderKey = computed(() => props.selectedFolderId ?? undefined)

const folderTree = computed<FolderNode[]>(() => {
  const nodes = new Map<string, FolderNode>()
  for (const folder of props.folders) {
    nodes.set(folder.folderId, { ...folder, children: [] })
  }

  const roots: FolderNode[] = []
  for (const folder of props.folders) {
    const node = nodes.get(folder.folderId)
    if (!node) continue
    const parent = folder.parentId === null ? undefined : nodes.get(folder.parentId)
    if (parent) parent.children.push(node)
    else roots.push(node)
  }
  return roots
})

function handleFolderClick(folder: FolderNode) {
  emit('select-folder', folder.folderId)
}

function handleCreateFolder() {
  emit('create-folder', props.selectedFolderId)
}
</script>

<template>
  <aside class="folder-sidebar">
    <header class="sidebar-header">
      <div class="app-title">校园笔记</div>
      <div class="user-row">
        <span class="username">{{ username }}</span>
        <el-tag class="role-tag" size="small" type="info">{{ role }}</el-tag>
        <el-button class="logout-button" link type="danger" @click="emit('logout')">
          退出登录
        </el-button>
      </div>
    </header>

    <el-scrollbar class="sidebar-body">
      <div class="sidebar-content">
        <el-button
          class="all-notes-button"
          :class="{ 'is-selected': isAllSelected }"
          :type="isAllSelected ? 'primary' : 'default'"
          @click="emit('select-all')"
        >
          全部笔记
        </el-button>

        <section class="sidebar-section">
          <div class="section-header">
            <span class="section-title">文件夹</span>
            <el-button
              class="add-button"
              size="small"
              circle
              aria-label="新建文件夹"
              @click="handleCreateFolder"
            >
              +
            </el-button>
          </div>
          <el-tree
            class="folder-tree"
            :data="folderTree"
            node-key="folderId"
            :props="treeProps"
            default-expand-all
            highlight-current
            :current-node-key="currentFolderKey"
            :expand-on-click-node="false"
            @node-click="handleFolderClick"
          />
        </section>

        <section class="sidebar-section">
          <div class="section-header">
            <span class="section-title">标签</span>
            <el-button
              class="add-button"
              size="small"
              circle
              aria-label="新建标签"
              @click="emit('create-tag')"
            >
              +
            </el-button>
          </div>
          <div class="tag-list">
            <el-tag
              v-for="tag in tags"
              :key="tag.tagId"
              class="sidebar-tag"
              :class="{ 'is-selected': tag.tagId === selectedTagId }"
              :type="tag.tagId === selectedTagId ? 'primary' : 'info'"
              :effect="tag.tagId === selectedTagId ? 'dark' : 'plain'"
              @click="emit('select-tag', tag.tagId)"
            >
              {{ tag.name }}
            </el-tag>
            <span v-if="tags.length === 0" class="sidebar-empty">暂无标签</span>
          </div>
        </section>
      </div>
    </el-scrollbar>
  </aside>
</template>

<style scoped>
.folder-sidebar {
  display: flex;
  flex: 0 0 240px;
  flex-direction: column;
  width: 240px;
  height: 100%;
  background: var(--el-bg-color, #fff);
  border-right: 1px solid var(--el-border-color-lighter);
}

.sidebar-header {
  padding: 16px;
  border-bottom: 1px solid var(--el-border-color-lighter);
}

.app-title {
  margin-bottom: 8px;
  font-size: 18px;
  font-weight: 600;
}

.user-row {
  display: flex;
  align-items: center;
  gap: 6px;
  min-width: 0;
}

.username {
  overflow: hidden;
  font-size: 13px;
  color: var(--el-text-color-regular);
  text-overflow: ellipsis;
  white-space: nowrap;
}

.logout-button {
  margin-left: auto;
}

.sidebar-body {
  flex: 1;
  min-height: 0;
}

.sidebar-content {
  padding: 12px;
}

.all-notes-button {
  width: 100%;
  margin-bottom: 16px;
}

.sidebar-section + .sidebar-section {
  margin-top: 20px;
}

.section-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 8px;
}

.section-title {
  font-size: 13px;
  color: var(--el-text-color-secondary);
}

.add-button {
  font-size: 14px;
  line-height: 1;
}

.folder-tree :deep(.el-tree-node__content) {
  height: 30px;
  border-radius: 4px;
}

.tag-list {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

.sidebar-tag {
  cursor: pointer;
}

.sidebar-empty {
  font-size: 12px;
  color: var(--el-text-color-placeholder);
}
</style>
