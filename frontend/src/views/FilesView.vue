<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import type { UploadRawFile, UploadRequestOptions } from 'element-plus'
import {
  ArrowLeft,
  Delete,
  Document,
  Download,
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

const fileCountText = computed(() => `${files.value.length} 个文件`)
const allowedTypesText = computed(() =>
  FILE_ALLOWED_EXTENSIONS.map((extension) => extension.toUpperCase()).join('、'),
)

function toMessage(error: unknown): string {
  return error instanceof Error ? error.message : '操作失败，请稍后重试'
}

async function loadFiles() {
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
  if (deletingId.value) return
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
          :disabled="uploading"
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

        <div v-loading="loading" class="table-wrap">
          <el-table :data="files" class="file-table" row-key="fileId">
            <el-table-column label="名称" min-width="200">
              <template #default="{ row }">
                <div class="file-name">
                  <el-icon class="file-name-icon"><Document /></el-icon>
                  <span class="file-name-text" :title="row.name">{{ row.name }}</span>
                </div>
              </template>
            </el-table-column>
            <el-table-column label="类型" width="90">
              <template #default="{ row }">
                <el-tag size="small" type="info" disable-transitions>
                  {{ typeLabel(row) }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="大小" width="100">
              <template #default="{ row }">{{ formatSize(row.size) }}</template>
            </el-table-column>
            <el-table-column label="创建时间" width="150">
              <template #default="{ row }">{{ formatDateTime(row.createdAt) }}</template>
            </el-table-column>
            <el-table-column label="操作" width="150" fixed="right">
              <template #default="{ row }">
                <el-button
                  link
                  type="primary"
                  :icon="Download"
                  :loading="downloadingId === row.fileId"
                  :disabled="deletingId === row.fileId"
                  @click="handleDownload(row)"
                >
                  下载
                </el-button>
                <el-button
                  link
                  type="danger"
                  :icon="Delete"
                  :loading="deletingId === row.fileId"
                  :disabled="downloadingId === row.fileId"
                  @click="handleDelete(row)"
                >
                  删除
                </el-button>
              </template>
            </el-table-column>
            <template #empty>
              <el-empty
                v-if="!loading && !loadError"
                class="table-empty"
                description="暂无资料，上传第一份课程资料吧"
                :image-size="80"
              />
              <span v-else-if="!loading" class="table-empty-text">
                资料加载失败，请点击“刷新”重试
              </span>
            </template>
          </el-table>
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

.file-name {
  display: flex;
  align-items: center;
  gap: 8px;
  min-width: 0;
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
