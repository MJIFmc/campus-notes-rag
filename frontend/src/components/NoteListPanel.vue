<script setup lang="ts">
import { ref, watch } from 'vue'
import type { NoteSummary } from '@/api/notes'

const props = defineProps<{
  notes: NoteSummary[]
  total: number
  page: number
  pageSize: number
  keyword: string
  selectedNoteId: string | null
  loading: boolean
}>()

const emit = defineEmits<{
  search: [keyword: string]
  'new-note': []
  'select-note': [noteId: string]
  'page-change': [page: number]
}>()

const searchKeyword = ref(props.keyword)

// Keep the local input in sync when the store changes the keyword elsewhere
// (e.g. trimmed on search or cleared by "全部笔记").
watch(
  () => props.keyword,
  (value) => {
    searchKeyword.value = value
  },
)

function handleSearch() {
  emit('search', searchKeyword.value)
}

function handleClear() {
  searchKeyword.value = ''
  emit('search', '')
}

function handlePageChange(value: number) {
  emit('page-change', value)
}

function formatUpdatedAt(value: string): string {
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return value
  return date.toLocaleString('zh-CN', { hour12: false })
}
</script>

<template>
  <div class="note-list-panel-content">
    <header class="panel-header">
      <div class="search-row">
        <el-input
          v-model="searchKeyword"
          class="search-input"
          placeholder="搜索笔记"
          clearable
          @keyup.enter="handleSearch"
          @clear="handleClear"
        />
        <el-button class="search-button" @click="handleSearch">搜索</el-button>
      </div>
      <el-button class="new-note-button" type="primary" @click="emit('new-note')">
        新建笔记
      </el-button>
    </header>

    <div v-loading="loading" class="note-list">
      <button
        v-for="note in notes"
        :key="note.noteId"
        type="button"
        class="note-list-item"
        :class="{ 'is-selected': note.noteId === selectedNoteId }"
        :aria-current="note.noteId === selectedNoteId ? 'true' : undefined"
        @click="emit('select-note', note.noteId)"
      >
        <span class="note-title">{{ note.title }}</span>
        <span class="note-time">{{ formatUpdatedAt(note.updatedAt) }}</span>
      </button>
      <div v-if="notes.length === 0 && !loading" class="note-list-empty">暂无笔记</div>
    </div>

    <footer v-if="total > pageSize" class="panel-footer">
      <el-pagination
        class="note-pagination"
        size="small"
        layout="prev, pager, next"
        :total="total"
        :page-size="pageSize"
        :current-page="page"
        @current-change="handlePageChange"
      />
    </footer>
  </div>
</template>

<style scoped>
.note-list-panel-content {
  display: flex;
  flex: 1 1 auto;
  flex-direction: column;
  width: 100%;
  min-height: 0;
  background: var(--el-bg-color, #fff);
}

.panel-header {
  display: flex;
  flex-direction: column;
  gap: 8px;
  padding: 12px;
  border-bottom: 1px solid var(--el-border-color-lighter);
}

.search-row {
  display: flex;
  gap: 8px;
}

.search-input {
  flex: 1;
  min-width: 0;
}

.search-button {
  flex: 0 0 auto;
}

.new-note-button {
  width: 100%;
}

.note-list {
  position: relative;
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  padding: 8px;
}

.note-list-item {
  display: flex;
  flex-direction: column;
  gap: 4px;
  width: 100%;
  padding: 10px 12px;
  margin: 0 0 6px;
  font: inherit;
  color: var(--el-text-color-primary);
  text-align: left;
  cursor: pointer;
  background: transparent;
  border: 1px solid transparent;
  border-radius: 6px;
}

.note-list-item:hover {
  background: var(--el-fill-color-light);
}

.note-list-item.is-selected {
  background: var(--el-color-primary-light-9);
  border-color: var(--el-color-primary-light-5);
}

.note-title {
  overflow: hidden;
  font-size: 14px;
  font-weight: 500;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.note-time {
  font-size: 12px;
  color: var(--el-text-color-secondary);
}

.note-list-empty {
  padding: 24px 0;
  font-size: 13px;
  color: var(--el-text-color-placeholder);
  text-align: center;
}

.panel-footer {
  display: flex;
  justify-content: center;
  padding: 8px 12px;
  border-top: 1px solid var(--el-border-color-lighter);
}
</style>
