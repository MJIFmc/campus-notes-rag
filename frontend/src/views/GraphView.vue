<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, onMounted, ref, shallowRef } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { ArrowLeft } from '@element-plus/icons-vue'
import { init, use } from 'echarts/core'
import type { ComposeOption, ECElementEvent, EChartsType } from 'echarts/core'
import { GraphChart } from 'echarts/charts'
import type { GraphSeriesOption } from 'echarts/charts'
import { TooltipComponent } from 'echarts/components'
import type { TooltipComponentOption } from 'echarts/components'
import { SVGRenderer } from 'echarts/renderers'
import { getGraph } from '@/api/graph'
import type { GraphData } from '@/api/graph'

use([GraphChart, TooltipComponent, SVGRenderer])

type GraphOption = ComposeOption<GraphSeriesOption | TooltipComponentOption>

const router = useRouter()
const loading = ref(true)
const loadError = ref<string | null>(null)
const graph = ref<GraphData>({ nodes: [], edges: [] })
const chartContainer = ref<HTMLDivElement | null>(null)
const chart = shallowRef<EChartsType | null>(null)

const nodeCount = computed(() => graph.value.nodes.length)
const edgeCount = computed(() => graph.value.edges.length)

function buildOption(data: GraphData): GraphOption {
  const degree = new Map<string, number>()
  for (const edge of data.edges) {
    degree.set(edge.sourceNoteId, (degree.get(edge.sourceNoteId) ?? 0) + 1)
    degree.set(edge.targetNoteId, (degree.get(edge.targetNoteId) ?? 0) + 1)
  }

  return {
    tooltip: {
      trigger: 'item',
      confine: true,
    },
    series: [
      {
        type: 'graph',
        layout: 'force',
        roam: true,
        draggable: true,
        top: 56,
        right: 56,
        bottom: 56,
        left: 56,
        label: {
          show: true,
          position: 'right',
          distance: 6,
          fontSize: 11,
          color: '#303133',
          formatter: '{b}',
        },
        labelLayout: {
          hideOverlap: true,
        },
        edgeSymbol: ['none', 'arrow'],
        edgeSymbolSize: 5,
        lineStyle: {
          color: '#c0c4cc',
          width: 0.8,
          opacity: 0.3,
          curveness: 0.05,
        },
        itemStyle: {
          color: '#409eff',
          borderColor: '#ffffff',
          borderWidth: 1.5,
        },
        emphasis: {
          focus: 'adjacency',
          label: { fontWeight: 'bold' },
          lineStyle: { color: '#409eff', width: 2, opacity: 1 },
        },
        force: {
          repulsion: Math.min(5000, 1000 + data.nodes.length * 100),
          edgeLength: [100, 220],
          gravity: 0.03,
          friction: 0.2,
          initLayout: 'circular',
        },
        data: data.nodes.map((node) => ({
          id: node.noteId,
          name: node.title,
          symbolSize: Math.min(44, 18 + (degree.get(node.noteId) ?? 0) * 2.5),
        })),
        links: data.edges.map((edge) => ({
          source: edge.sourceNoteId,
          target: edge.targetNoteId,
        })),
      },
    ],
  }
}

function handleChartClick(params: ECElementEvent) {
  if (params.dataType !== 'node') return
  const data = params.data as unknown as { id?: string }
  if (!data.id) return
  router.push({ name: 'home', query: { note: data.id } })
}

function handleResize() {
  chart.value?.resize()
}

function renderChart() {
  if (!chartContainer.value || chart.value) return
  const instance = init(chartContainer.value, null, { renderer: 'svg' })
  instance.setOption(buildOption(graph.value))
  instance.on('click', handleChartClick)
  chart.value = instance
}

async function loadGraph() {
  loading.value = true
  loadError.value = null
  chart.value?.dispose()
  chart.value = null
  graph.value = { nodes: [], edges: [] }
  try {
    graph.value = await getGraph()
  } catch (error) {
    const message = error instanceof Error ? error.message : '知识图谱加载失败'
    loadError.value = message
    ElMessage.error(message)
  } finally {
    loading.value = false
  }
  if (graph.value.nodes.length > 0) {
    await nextTick()
    renderChart()
  }
}

function handleBack() {
  router.push({ name: 'home' })
}

onMounted(() => {
  window.addEventListener('resize', handleResize)
  void loadGraph()
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', handleResize)
  chart.value?.dispose()
  chart.value = null
})
</script>

<template>
  <div class="graph-page">
    <header class="graph-header">
      <el-button class="back-button" :icon="ArrowLeft" @click="handleBack">返回笔记</el-button>
      <h1 class="graph-title">知识图谱</h1>
      <span v-if="!loading" class="graph-count">
        {{ nodeCount }} 篇笔记 · {{ edgeCount }} 条链接
      </span>
    </header>

    <main v-loading="loading" class="graph-body">
      <div
        v-show="!loading && !loadError && nodeCount > 0"
        ref="chartContainer"
        class="graph-canvas"
      />
      <div v-if="!loading && loadError" class="graph-state">
        <el-empty :description="`知识图谱加载失败：${loadError}`">
          <el-button type="primary" @click="loadGraph">重试</el-button>
        </el-empty>
      </div>
      <div v-else-if="!loading && nodeCount === 0" class="graph-state">
        <el-empty description="暂无笔记，创建笔记并用 [[标题]] 建立双链后即可看到知识图谱" />
      </div>
    </main>
  </div>
</template>

<style scoped>
.graph-page {
  display: flex;
  flex-direction: column;
  height: 100vh;
  overflow: hidden;
  background: var(--el-bg-color-page, #f5f7fa);
}

.graph-header {
  display: flex;
  flex: 0 0 auto;
  align-items: center;
  gap: 16px;
  padding: 12px 20px;
  background: var(--el-bg-color, #fff);
  border-bottom: 1px solid var(--el-border-color-lighter);
}

.graph-title {
  margin: 0;
  font-size: 18px;
  font-weight: 600;
  color: var(--el-text-color-primary);
}

.graph-count {
  margin-left: auto;
  font-size: 13px;
  color: var(--el-text-color-secondary);
}

.graph-body {
  position: relative;
  flex: 1 1 auto;
  min-height: 0;
}

.graph-canvas {
  width: 100%;
  height: 100%;
}

.graph-state {
  display: flex;
  align-items: center;
  justify-content: center;
  height: 100%;
}
</style>
