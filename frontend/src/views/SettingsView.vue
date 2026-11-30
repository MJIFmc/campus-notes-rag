<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { ArrowLeft, Refresh, Search } from '@element-plus/icons-vue'
import { getAiSettings } from '@/api/ai'
import type { AiSettings } from '@/api/ai'
import { getRagSettings, reindexNotes } from '@/api/rag'
import type { RagSettings } from '@/api/rag'

type StatTone = 'default' | 'success' | 'warning' | 'primary' | 'danger'

interface IndexStat {
  key: string
  label: string
  value: number
  tone: StatTone
}

const REINDEX_REFRESH_DELAY = 1500

const router = useRouter()

const loading = ref(true)
const refreshing = ref(false)
const reindexing = ref(false)
const loadError = ref<string | null>(null)
const settings = ref<RagSettings | null>(null)
const queuedCount = ref<number | null>(null)
const aiSettings = ref<AiSettings | null>(null)
const aiLoading = ref(true)
const aiError = ref<string | null>(null)

let refreshTimer: ReturnType<typeof setTimeout> | null = null

const indexStats = computed<IndexStat[]>(() => {
  const data = settings.value
  const pending = data?.pendingNotes ?? 0
  const processing = data?.processingNotes ?? 0
  const failed = data?.failedNotes ?? 0
  return [
    { key: 'total', label: '笔记总数', value: data?.totalNotes ?? 0, tone: 'default' },
    { key: 'indexed', label: '已索引', value: data?.indexedNotes ?? 0, tone: 'success' },
    { key: 'pending', label: '待处理', value: pending, tone: pending > 0 ? 'warning' : 'default' },
    {
      key: 'processing',
      label: '处理中',
      value: processing,
      tone: processing > 0 ? 'primary' : 'default',
    },
    { key: 'failed', label: '失败', value: failed, tone: failed > 0 ? 'danger' : 'default' },
  ]
})

function toMessage(error: unknown): string {
  return error instanceof Error ? error.message : '操作失败，请稍后重试'
}

async function loadSettings() {
  loading.value = true
  loadError.value = null
  try {
    settings.value = await getRagSettings()
  } catch (error) {
    const message = toMessage(error)
    loadError.value = message
    ElMessage.error(message)
  } finally {
    loading.value = false
  }
}

async function refreshSettings() {
  refreshing.value = true
  try {
    settings.value = await getRagSettings()
    loadError.value = null
  } catch (error) {
    ElMessage.error(toMessage(error))
  } finally {
    refreshing.value = false
  }
}

function scheduleRefresh() {
  if (refreshTimer) clearTimeout(refreshTimer)
  refreshTimer = setTimeout(() => {
    refreshTimer = null
    void refreshSettings()
  }, REINDEX_REFRESH_DELAY)
}

async function loadAiSettings() {
  aiLoading.value = true
  aiError.value = null
  try {
    aiSettings.value = await getAiSettings()
  } catch (error) {
    aiError.value = toMessage(error)
  } finally {
    aiLoading.value = false
  }
}

async function handleReindex() {
  reindexing.value = true
  try {
    const { queued } = await reindexNotes()
    queuedCount.value = queued
    ElMessage.success(`已加入重建队列：${queued} 篇笔记`)
    scheduleRefresh()
  } catch (error) {
    ElMessage.error(toMessage(error))
  } finally {
    reindexing.value = false
  }
}

function handleBack() {
  router.push({ name: 'home' })
}

function handleOpenSearch() {
  router.push({ name: 'search' })
}

onMounted(() => {
  void loadSettings()
  void loadAiSettings()
})

onBeforeUnmount(() => {
  if (refreshTimer) {
    clearTimeout(refreshTimer)
    refreshTimer = null
  }
})
</script>

<template>
  <div class="settings-page">
    <header class="settings-header">
      <el-button class="back-button" :icon="ArrowLeft" @click="handleBack">返回笔记</el-button>
      <h1 class="settings-title">设置</h1>
      <el-button class="search-link" link type="primary" :icon="Search" @click="handleOpenSearch">
        语义搜索
      </el-button>
    </header>

    <main v-loading="loading" class="settings-body">
      <el-alert
        class="config-notice"
        type="info"
        :closable="false"
        show-icon
        title="RAG 配置由后端统一管理"
        description="本页仅展示当前生效的配置；配置修改由后端统一管理，后续版本将提供在线编辑（预留 PATCH）。"
      />

      <el-card class="settings-card">
        <template #header>
          <div class="card-header">
            <h2 class="card-title">RAG 配置</h2>
            <el-tag size="small" type="info" effect="plain">只读</el-tag>
          </div>
        </template>
        <el-descriptions :column="2" border>
          <el-descriptions-item label="提供方">
            {{ settings?.provider ?? '—' }}
          </el-descriptions-item>
          <el-descriptions-item label="服务地址">
            {{ settings?.baseUrl ?? '—' }}
          </el-descriptions-item>
          <el-descriptions-item label="模型">
            {{ settings?.model ?? '—' }}
          </el-descriptions-item>
          <el-descriptions-item label="向量维度">
            {{ settings ? `${settings.dimension} 维` : '—' }}
          </el-descriptions-item>
        </el-descriptions>
      </el-card>

      <el-card class="settings-card">
        <template #header>
          <div class="card-header">
            <h2 class="card-title">AI 配置</h2>
            <el-tag size="small" type="info" effect="plain">只读</el-tag>
          </div>
        </template>

        <div v-if="aiError && !aiSettings" class="settings-state">
          <el-empty :description="`AI 配置加载失败：${aiError}`">
            <el-button type="primary" @click="loadAiSettings">重试</el-button>
          </el-empty>
        </div>
        <div v-else v-loading="aiLoading" class="ai-config-body">
          <el-descriptions :column="2" border>
            <el-descriptions-item label="提供方">
              {{ aiSettings?.provider ?? '—' }}
            </el-descriptions-item>
            <el-descriptions-item label="服务地址">
              {{ aiSettings?.baseUrl ?? '—' }}
            </el-descriptions-item>
            <el-descriptions-item label="模型">
              {{ aiSettings?.model ?? '—' }}
            </el-descriptions-item>
            <el-descriptions-item label="配置状态">
              <el-tag
                v-if="aiSettings"
                size="small"
                :type="aiSettings.configured ? 'success' : 'warning'"
                effect="plain"
              >
                {{ aiSettings.configured ? '已配置' : '未配置' }}
              </el-tag>
              <span v-else>—</span>
            </el-descriptions-item>
          </el-descriptions>

          <el-alert
            v-if="aiSettings && !aiSettings.configured"
            class="ai-config-warning"
            type="warning"
            :closable="false"
            show-icon
            title="AI 服务尚未配置"
            description="请在本地 .env 或后端环境变量中设置 API Key 后重启后端，AI 问答即可使用。"
          />

          <p class="ai-config-hint">
            AI 问答使用后端配置的 OpenAI 兼容接口，可配置
            AI_PROVIDER、AI_BASE_URL、AI_MODEL、AI_API_KEY
            等环境变量。本页只读展示，不显示密钥；在线修改（PATCH）为后续版本预留。
          </p>
        </div>
      </el-card>

      <el-card class="settings-card">
        <template #header>
          <div class="card-header">
            <h2 class="card-title">索引状态</h2>
            <el-button
              link
              type="primary"
              :icon="Refresh"
              :loading="refreshing"
              :disabled="loading"
              @click="refreshSettings"
            >
              刷新
            </el-button>
          </div>
        </template>

        <div v-if="loadError && !settings" class="settings-state">
          <el-empty :description="`设置加载失败：${loadError}`">
            <el-button type="primary" @click="loadSettings">重试</el-button>
          </el-empty>
        </div>
        <div v-else class="index-grid">
          <div v-for="stat in indexStats" :key="stat.key" class="index-stat">
            <span class="index-label">{{ stat.label }}</span>
            <span class="index-value" :class="`is-${stat.tone}`">{{ stat.value }}</span>
          </div>
        </div>
      </el-card>

      <el-card class="settings-card">
        <template #header>
          <h2 class="card-title">索引维护</h2>
        </template>
        <p class="maintenance-text">
          重建会为当前账号的全部非空笔记重新切分并生成向量。索引在后台异步执行，不影响笔记编辑与其他功能。
        </p>
        <div class="maintenance-actions">
          <el-button
            type="primary"
            :icon="Refresh"
            :loading="reindexing"
            :disabled="loading"
            @click="handleReindex"
          >
            重建全部索引
          </el-button>
          <span v-if="queuedCount !== null" class="queued-note">
            已加入队列：{{ queuedCount }} 篇笔记，索引状态将稍后自动刷新。
          </span>
        </div>
      </el-card>
    </main>
  </div>
</template>

<style scoped>
.settings-page {
  min-height: 100vh;
  color: var(--el-text-color-primary);
  background: var(--el-bg-color-page, #f5f7fa);
}

.settings-header {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 12px 20px;
  background: var(--el-bg-color, #fff);
  border-bottom: 1px solid var(--el-border-color-lighter);
}

.settings-title {
  margin: 0;
  font-size: 18px;
  font-weight: 600;
  color: var(--el-text-color-primary);
}

.search-link {
  margin-left: auto;
}

.settings-body {
  display: flex;
  flex-direction: column;
  gap: 16px;
  max-width: 900px;
  padding: 24px;
  margin: 0 auto;
}

.config-notice {
  flex: 0 0 auto;
}

.card-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.card-title {
  margin: 0;
  font-size: 16px;
  font-weight: 600;
}

.settings-state {
  display: flex;
  align-items: center;
  justify-content: center;
  min-height: 180px;
}

.index-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(120px, 1fr));
  gap: 12px;
}

.index-stat {
  display: flex;
  flex-direction: column;
  gap: 6px;
  padding: 12px;
  background: var(--el-fill-color-lighter);
  border-radius: 6px;
}

.index-label {
  font-size: 13px;
  color: var(--el-text-color-secondary);
}

.index-value {
  font-size: 24px;
  font-weight: 600;
  font-variant-numeric: tabular-nums;
  color: var(--el-text-color-primary);
}

.index-value.is-success {
  color: var(--el-color-success);
}

.index-value.is-warning {
  color: var(--el-color-warning);
}

.index-value.is-primary {
  color: var(--el-color-primary);
}

.index-value.is-danger {
  color: var(--el-color-danger);
}

.ai-config-body {
  min-height: 80px;
}

.ai-config-warning {
  margin-top: 12px;
}

.ai-config-hint {
  margin: 12px 0 0;
  font-size: 12px;
  line-height: 1.7;
  color: var(--el-text-color-secondary);
}

.maintenance-text {
  margin: 0 0 16px;
  font-size: 13px;
  line-height: 1.7;
  color: var(--el-text-color-regular);
}

.maintenance-actions {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 12px;
}

.queued-note {
  font-size: 12px;
  color: var(--el-text-color-secondary);
}

@media (max-width: 640px) {
  .settings-header {
    flex-wrap: wrap;
    gap: 8px;
    padding: 12px 16px;
  }

  .settings-body {
    padding: 16px;
  }
}
</style>
