<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import type { UploadRawFile, UploadRequestOptions } from 'element-plus'
import {
  ArrowDown,
  ArrowLeft,
  ArrowUp,
  Delete,
  Document,
  Download,
  Rank,
  Refresh,
  UploadFilled,
} from '@element-plus/icons-vue'
import {
  FILE_ACCEPT,
  FILE_ALLOWED_EXTENSIONS,
  FILE_MAX_SIZE_BYTES,
  FILE_MAX_SIZE_MB,
  deleteFile,
  downloadFile,
  fileExtension,
  isAllowedExtension,
  listFiles,
  reorderFiles,
  uploadFile,
} from '@/api/files'
import type { FileAsset } from '@/api/files'

const router = useRouter()

const files = ref<FileAsset[]>([])
const loading = ref(true)
const loadError = ref<string | null>(null)
const uploading = ref(false)
const uploadPercent = ref(0)
const deletingId = ref<string | null>(null)
const downloadingId = ref<string | null>(null)
const reordering = ref(false)
const draggingId = ref<string | null>(null)
const dragOverId = ref<string | null>(null)

const fileCountText = computed(() => `${files.value.length} 个文件`)
const canReorder = computed(
  () =>
    !loading.value &&
    !uploading.value &&
    !reordering.value &&
    !deletingId.value &&
    files.value.length > 1,
)
const allowedTypesText = computed(() =>
  FILE_ALLOWED_EXTENSIONS.map((extension) => extension.toUpperCase()).join('、'),
)

function toMessage(error: unknown): string {
  return error instanceof Error ? error.message : '操作失败，请稍后重试'
}

async function loadFiles() {
  if (reordering.value) return
  loading.value = true
  loadError.value = null
  try {
    const response = await listFiles()
    files.value = response.items
  } catch (error) {
    const message = toMessage(error)
    loadError.value = message
    ElMessage.error(message)
  } finally {
    loading.value = false
  }
}

function beforeUpload(file: UploadRawFile): boolean {
  if (!isAllowedExtension(fileExtension(file.name))) {
    ElMessage.error(`仅支持 ${allowedTypesText.value} 格式的文件`)
    return false
  }
  if (file.size > FILE_MAX_SIZE_BYTES) {
    ElMessage.error(`文件大小不能超过 ${FILE_MAX_SIZE_MB}MB`)
    return false
  }
  if (file.size === 0) {
    ElMessage.error('文件不能为空')
    return false
  }
  return true
}

async function handleUpload(options: UploadRequestOptions): Promise<void> {
  uploading.value = true
  uploadPercent.value = 0
  try {
    const created = await uploadFile(options.file, (percent) => {
      uploadPercent.value = percent
    })
    files.value = [created, ...files.value.filter((file) => file.fileId !== created.fileId)]
    loadError.value = null
    ElMessage.success(`已上传「${created.name}」`)
  } catch (error) {
    ElMessage.error(toMessage(error))
    throw error
  } finally {
    uploading.value = false
  }
}

async function handleDownload(file: FileAsset) {
  if (downloadingId.value) return
  downloadingId.value = file.fileId
  try {
    await downloadFile(file.fileId, file.name)
    ElMessage.success('下载已开始')
  } catch (error) {
    ElMessage.error(toMessage(error))
  } finally {
    downloadingId.value = null
  }
}

async function handleDelete(file: FileAsset) {
  if (deletingId.value || reordering.value) return
  try {
    await ElMessageBox.confirm(`确定删除资料「${file.name}」？删除后无法恢复。`, '删除资料', {
      confirmButtonText: '删除',
      cancelButtonText: '取消',
      type: 'warning',
    })
  } catch {
    return
  }
  deletingId.value = file.fileId
  try {
    await deleteFile(file.fileId)
    files.value = files.value.filter((item) => item.fileId !== file.fileId)
    ElMessage.success('资料已删除')
  } catch (error) {
    ElMessage.error(toMessage(error))
  } finally {
    deletingId.value = null
  }
}

function moveBefore(list: FileAsset[], draggedId: string, targetId: string): FileAsset[] | null {
  const dragged = list.find((item) => item.fileId === draggedId)
  if (!dragged || draggedId === targetId) return null
  const withoutDragged = list.filter((item) => item.fileId !== draggedId)
  const targetIndex = withoutDragged.findIndex((item) => item.fileId === targetId)
  if (targetIndex < 0) return null
  return [...withoutDragged.slice(0, targetIndex), dragged, ...withoutDragged.slice(targetIndex)]
}

function moveByOffset(list: FileAsset[], fileId: string, offset: number): FileAsset[] | null {
  const index = list.findIndex((item) => item.fileId === fileId)
  const targetIndex = index + offset
  if (index < 0 || targetIndex < 0 || targetIndex >= list.length) return null
  const next = [...list]
  const [item] = next.splice(index, 1)
  if (!item) return null
  next.splice(targetIndex, 0, item)
  return next
}

async function persistOrder(next: FileAsset[], previous: FileAsset[]) {
  if (reordering.value) return
  files.value = next
  reordering.value = true
  try {
    const response = await reorderFiles(next.map((item) => item.fileId))
    files.value = response.items
    ElMessage.success('排序已保存')
  } catch (error) {
    files.value = previous
    ElMessage.error(toMessage(error))
  } finally {
    reordering.value = false
  }
}

function handleDragStart(event: DragEvent, file: FileAsset) {
  if (!canReorder.value) {
    event.preventDefault()
    return
  }
  draggingId.value = file.fileId
  dragOverId.value = null
  if (event.dataTransfer) {
    event.dataTransfer.effectAllowed = 'move'
    event.dataTransfer.setData('text/plain', file.fileId)
  }
}

function handleDragOver(event: DragEvent, file: FileAsset) {
  if (!draggingId.value && !reordering.value) return
  if (draggingId.value === file.fileId) return
  event.preventDefault()
  if (event.dataTransfer) event.dataTransfer.dropEffect = 'move'
  dragOverId.value = file.fileId
}

function handleDragLeave(event: DragEvent, file: FileAsset) {
  const current = event.currentTarget as HTMLElement | null
  if (current && event.relatedTarget instanceof Node && current.contains(event.relatedTarget)) {
    return
  }
  if (dragOverId.value === file.fileId) dragOverId.value = null
}

async function handleDrop(event: DragEvent, target: FileAsset) {
  event.preventDefault()
  const draggedId = draggingId.value ?? event.dataTransfer?.getData('text/plain') ?? null
  draggingId.value = null
  dragOverId.value = null
  if (!draggedId || draggedId === target.fileId || !canReorder.value) return
  const previous = files.value
  const next = moveBefore(previous, draggedId, target.fileId)
  if (!next) return
  await persistOrder(next, previous)
}

function handleDragEnd() {
  draggingId.value = null
  dragOverId.value = null
}

async function handleMove(file: FileAsset, offset: number) {
  if (!canReorder.value) return
  const previous = files.value
  const next = moveByOffset(previous, file.fileId, offset)
  if (!next) return
  await persistOrder(next, previous)
}

function typeLabel(file: FileAsset): string {
  const extension = fileExtension(file.name)
  return extension ? extension.toUpperCase() : '文件'
}

function formatSizeValue(value: number): string {
  return value >= 10 ? value.toFixed(0) : value.toFixed(1)
}

function formatSize(bytes: number): string {
  if (!Number.isFinite(bytes) || bytes < 0) return '-'
  if (bytes < 1024) return `${bytes} B`
  if (bytes < 1024 * 1024) return `${formatSizeValue(bytes / 1024)} KB`
  if (bytes < 1024 * 1024 * 1024) return `${formatSizeValue(bytes / (1024 * 1024))} MB`
  return `${formatSizeValue(bytes / (1024 * 1024 * 1024))} GB`
}

function pad(value: number): string {
  return String(value).padStart(2, '0')
}

function formatDateTime(value: string): string {
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return value
  return (
    `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}` +
    ` ${pad(date.getHours())}:${pad(date.getMinutes())}`
  )
}

function handleBack() {
  router.push({ name: 'home' })
}

onMounted(loadFiles)
</script>

<template>
  <div class="files-page">
    <header class="files-header">
      <el-button class="back-button" :icon="ArrowLeft" @click="handleBack">返回笔记</el-button>
      <div class="header-title-group">
        <h1 class="files-title">课程资料</h1>
        <span class="files-subtitle">上传、下载与管理你的课程资料</span>
      </div>
    </header>

    <main class="files-body">
      <el-card class="upload-card" shadow="never">
        <template #header>
          <span class="card-title">上传资料</span>
        </template>
        <el-upload
          class="upload-uploader"
          drag
          :accept="FILE_ACCEPT"
          :show-file-list="false"
          :disabled="uploading || reordering"
          :before-upload="beforeUpload"
          :http-request="handleUpload"
        >
          <el-icon class="upload-icon"><UploadFilled /></el-icon>
          <div class="upload-text">将文件拖到此处，或 <em>点击上传</em></div>
          <div class="upload-hint">
            支持 {{ allowedTypesText }}，单个文件不超过 {{ FILE_MAX_SIZE_MB }}MB
          </div>
        </el-upload>
        <el-progress
          v-if="uploading"
          class="upload-progress"
          :percentage="uploadPercent"
          :stroke-width="6"
        />
      </el-card>

      <el-card class="list-card" shadow="never">
        <template #header>
          <div class="card-header">
            <span class="card-title">我的资料</span>
            <div class="card-header-actions">
              <span v-if="!loading" class="file-count">{{ fileCountText }}</span>
              <el-button
                class="refresh-button"
                link
                type="primary"
                :icon="Refresh"
                :loading="loading"
                :disabled="reordering"
                @click="loadFiles"
              >
                刷新
              </el-button>
            </div>
          </div>
        </template>

        <el-alert
          v-if="loadError"
          class="load-error"
          type="error"
          :closable="false"
          show-icon
          :title="`资料加载失败：${loadError}`"
        />

        <p v-if="!loading && !loadError && files.length > 1" class="sort-hint">
          拖动左侧手柄或使用上下按钮调整顺序，排序结果会自动保存。
        </p>

        <div v-loading="loading || reordering" class="table-wrap">
          <div v-if="!loading && !loadError && files.length === 0" class="table-empty">
            <el-empty description="暂无资料，上传第一份课程资料吧" :image-size="80" />
          </div>
          <span v-else-if="!loading && loadError" class="table-empty-text">
            资料加载失败，请点击“刷新”重试
          </span>
          <ul v-else-if="!loading" class="file-list" aria-label="资料列表">
            <li class="file-row file-row-header" aria-hidden="true">
              <span class="col-handle">排序</span>
              <span class="col-name">名称</span>
              <span class="col-meta">
                <span class="col-type">类型</span>
                <span class="col-size">大小</span>
                <span class="col-time">创建时间</span>
              </span>
              <span class="col-actions">操作</span>
            </li>
            <li
              v-for="(row, index) in files"
              :key="row.fileId"
              class="file-row"
              :class="{
                'is-dragging': draggingId === row.fileId,
                'is-drag-over': dragOverId === row.fileId,
                'is-reordering': reordering,
              }"
              @dragover="handleDragOver($event, row)"
              @dragleave="handleDragLeave($event, row)"
              @drop="handleDrop($event, row)"
            >
              <span class="col-handle">
                <button
                  type="button"
                  class="drag-handle"
                  :draggable="canReorder"
                  :disabled="!canReorder"
                  :aria-label="`拖动调整 ${row.name} 的顺序`"
                  title="拖动排序"
                  @dragstart="handleDragStart($event, row)"
                  @dragend="handleDragEnd"
                >
                  <el-icon><Rank /></el-icon>
                </button>
                <span class="order-buttons">
                  <button
                    type="button"
                    class="order-button"
                    :disabled="!canReorder || index === 0"
                    :aria-label="`上移 ${row.name}`"
                    title="上移"
                    @click="handleMove(row, -1)"
                  >
                    <el-icon><ArrowUp /></el-icon>
                  </button>
                  <button
                    type="button"
                    class="order-button"
                    :disabled="!canReorder || index === files.length - 1"
                    :aria-label="`下移 ${row.name}`"
                    title="下移"
                    @click="handleMove(row, 1)"
                  >
                    <el-icon><ArrowDown /></el-icon>
                  </button>
                </span>
              </span>
              <span class="col-name">
                <el-icon class="file-name-icon"><Document /></el-icon>
                <span class="file-name-text" :title="row.name">{{ row.name }}</span>
              </span>
              <span class="col-meta">
                <span class="col-type">
                  <el-tag size="small" type="info" disable-transitions>
                    {{ typeLabel(row) }}
                  </el-tag>
                </span>
                <span class="col-size">{{ formatSize(row.size) }}</span>
                <span class="col-time">{{ formatDateTime(row.createdAt) }}</span>
              </span>
              <span class="col-actions">
                <el-button
                  link
                  type="primary"
                  :icon="Download"
                  :loading="downloadingId === row.fileId"
                  :disabled="deletingId === row.fileId || reordering"
                  @click="handleDownload(row)"
                >
                  下载
                </el-button>
                <el-button
                  link
                  type="danger"
                  :icon="Delete"
                  :loading="deletingId === row.fileId"
                  :disabled="downloadingId === row.fileId || reordering"
                  @click="handleDelete(row)"
                >
                  删除
                </el-button>
              </span>
            </li>
          </ul>
        </div>
      </el-card>
    </main>
  </div>
</template>

<style scoped>
.files-page {
  display: flex;
  flex-direction: column;
  min-height: 100vh;
  color: var(--el-text-color-primary);
  background: var(--el-bg-color-page, #f5f7fa);
}

.files-header {
  display: flex;
  flex: 0 0 auto;
  align-items: center;
  gap: 16px;
  padding: 12px 20px;
  background: var(--el-bg-color, #fff);
  border-bottom: 1px solid var(--el-border-color-lighter);
}

.header-title-group {
  display: flex;
  align-items: baseline;
  gap: 10px;
  min-width: 0;
}

.files-title {
  margin: 0;
  font-size: 18px;
  font-weight: 600;
}

.files-subtitle {
  overflow: hidden;
  font-size: 13px;
  color: var(--el-text-color-secondary);
  text-overflow: ellipsis;
  white-space: nowrap;
}

.files-body {
  display: flex;
  flex: 1 1 auto;
  flex-direction: column;
  gap: 16px;
  width: 100%;
  max-width: 1000px;
  padding: 20px 24px 32px;
  margin: 0 auto;
}

.card-title {
  font-size: 15px;
  font-weight: 600;
}

.upload-card :deep(.el-card__body) {
  padding: 16px;
}

.upload-uploader {
  width: 100%;
}

.upload-uploader :deep(.el-upload) {
  width: 100%;
}

.upload-uploader :deep(.el-upload-dragger) {
  padding: 28px 16px;
  border-radius: 8px;
}

.upload-icon {
  margin-bottom: 8px;
  font-size: 44px;
  color: var(--el-color-primary);
}

.upload-text {
  font-size: 14px;
  color: var(--el-text-color-regular);
}

.upload-text em {
  font-style: normal;
  color: var(--el-color-primary);
}

.upload-hint {
  margin-top: 6px;
  font-size: 12px;
  color: var(--el-text-color-secondary);
}

.upload-progress {
  margin-top: 12px;
}

.card-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.card-header-actions {
  display: flex;
  align-items: center;
  gap: 12px;
}

.file-count {
  font-size: 13px;
  color: var(--el-text-color-secondary);
}

.load-error {
  margin-bottom: 12px;
}

.table-wrap {
  min-height: 120px;
}

.sort-hint {
  margin: 0 0 10px;
  font-size: 12px;
  color: var(--el-text-color-secondary);
}

.file-list {
  padding: 0;
  margin: 0;
  overflow: hidden;
  list-style: none;
  border: 1px solid var(--el-border-color-lighter);
  border-radius: 6px;
}

.file-row {
  display: grid;
  grid-template-columns: 96px minmax(140px, 1fr) minmax(260px, 360px) 150px;
  gap: 12px;
  align-items: center;
  padding: 8px 12px;
  background: var(--el-bg-color, #fff);
  border-top: 1px solid var(--el-border-color-lighter);
  transition:
    background-color 0.15s ease,
    box-shadow 0.15s ease,
    opacity 0.15s ease;
}

.file-row-header {
  font-size: 12px;
  font-weight: 600;
  color: var(--el-text-color-secondary);
  background: var(--el-fill-color-light);
  border-top: none;
}

.file-row.is-dragging {
  opacity: 0.45;
}

.file-row.is-drag-over {
  background: var(--el-color-primary-light-9);
  box-shadow: inset 0 2px 0 var(--el-color-primary);
}

.file-row.is-reordering {
  cursor: progress;
}

.col-handle {
  display: flex;
  align-items: center;
  gap: 2px;
}

.drag-handle,
.order-button {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 22px;
  height: 24px;
  padding: 0;
  color: var(--el-text-color-secondary);
  cursor: grab;
  background: transparent;
  border: 0;
  border-radius: 4px;
}

.drag-handle:hover:not(:disabled),
.order-button:hover:not(:disabled) {
  color: var(--el-color-primary);
  background: var(--el-fill-color-light);
}

.drag-handle:focus-visible,
.order-button:focus-visible {
  outline: 2px solid var(--el-color-primary);
  outline-offset: 1px;
}

.drag-handle:disabled,
.order-button:disabled {
  cursor: not-allowed;
  opacity: 0.35;
}

.order-buttons {
  display: inline-flex;
}

.order-button {
  cursor: pointer;
  font-size: 12px;
}

.col-name {
  display: flex;
  align-items: center;
  gap: 8px;
  min-width: 0;
}

.col-meta {
  display: grid;
  grid-template-columns: 64px 80px minmax(0, 1fr);
  gap: 12px;
  align-items: center;
  min-width: 0;
  font-size: 13px;
  color: var(--el-text-color-regular);
}

.col-type {
  min-width: 0;
}

.col-size {
  font-variant-numeric: tabular-nums;
}

.col-time {
  font-variant-numeric: tabular-nums;
  white-space: nowrap;
}

.col-actions {
  display: flex;
  justify-content: flex-end;
  gap: 4px;
}

.col-actions :deep(.el-button + .el-button) {
  margin-left: 0;
}

.file-name-icon {
  flex: 0 0 auto;
  color: var(--el-color-primary);
}

.file-name-text {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.table-empty {
  padding: 8px 0;
}

.table-empty-text {
  font-size: 13px;
  color: var(--el-text-color-secondary);
}

@media (max-width: 860px) {
  .file-row-header {
    display: none;
  }

  .file-row {
    grid-template-columns: auto minmax(0, 1fr) auto;
    grid-template-areas:
      'handle name actions'
      'meta meta meta';
    row-gap: 6px;
    padding: 10px 12px;
  }

  .col-handle {
    grid-area: handle;
  }

  .col-name {
    grid-area: name;
  }

  .col-meta {
    grid-area: meta;
    display: flex;
    flex-wrap: wrap;
    gap: 6px 12px;
    padding-left: 4px;
  }

  .col-actions {
    grid-area: actions;
  }
}

@media (max-width: 640px) {
  .files-header {
    flex-wrap: wrap;
    gap: 8px;
    padding: 12px 16px;
  }

  .files-subtitle {
    display: none;
  }

  .files-body {
    padding: 12px;
  }
}
</style>
