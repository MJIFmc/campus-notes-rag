import type { GraphData, GraphEdge } from '@/api/graph'

/**
 * Curvature applied to the two directed edges of a bidirectional link pair.
 * ECharts bends the edges on opposite sides, so a larger value keeps both
 * arrows visually separate instead of overlapping into a single line.
 */
export const BIDIRECTIONAL_CURVENESS = 0.18

/** Curvature for a single directed edge (still slightly curved for readability). */
export const UNIDIRECTIONAL_CURVENESS = 0.06

export interface GraphLinkOption {
  source: string
  target: string
  lineStyle: {
    curveness: number
  }
}

function edgeKey(source: string, target: string): string {
  return `${source}\u0000${target}`
}

/**
 * Build ECharts link options. The backend semantics are fixed:
 * source = the note that writes `[[...]]`, target = the referenced note.
 * Links are never reversed here.
 */
export function buildGraphLinks(edges: GraphEdge[]): GraphLinkOption[] {
  const existing = new Set(edges.map((edge) => edgeKey(edge.sourceNoteId, edge.targetNoteId)))
  return edges.map((edge) => {
    const hasReverse =
      edge.sourceNoteId !== edge.targetNoteId &&
      existing.has(edgeKey(edge.targetNoteId, edge.sourceNoteId))
    return {
      source: edge.sourceNoteId,
      target: edge.targetNoteId,
      lineStyle: {
        curveness: hasReverse ? BIDIRECTIONAL_CURVENESS : UNIDIRECTIONAL_CURVENESS,
      },
    }
  })
}

/** Escape user-controlled note titles before putting them into HTML tooltips. */
export function escapeHtml(value: string): string {
  return value
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
    .replace(/'/g, '&#39;')
}

export interface GraphTooltipParams {
  dataType?: string
  data?: {
    id?: string
    source?: string
    target?: string
    name?: string
  }
  name?: string
}

/**
 * Build a tooltip that states the direction explicitly instead of relying on
 * arrowheads alone. All titles are escaped because ECharts renders tooltip
 * strings as HTML.
 */
export function formatGraphTooltip(
  params: GraphTooltipParams,
  data: Pick<GraphData, 'nodes'>,
): string {
  if (params.dataType === 'edge') {
    const titleById = new Map(data.nodes.map((node) => [node.noteId, node.title]))
    const source = titleById.get(String(params.data?.source ?? '')) ?? '未知笔记'
    const target = titleById.get(String(params.data?.target ?? '')) ?? '未知笔记'
    return `<strong>引用关系</strong><br/>${escapeHtml(source)} 引用了 ${escapeHtml(target)}`
  }

  const title = params.data?.name ?? params.name ?? ''
  return `<strong>${escapeHtml(title)}</strong>`
}
