import { describe, expect, it } from 'vitest'
import {
  BIDIRECTIONAL_CURVENESS,
  UNIDIRECTIONAL_CURVENESS,
  buildGraphLinks,
  escapeHtml,
  formatGraphTooltip,
} from '@/utils/graph'

describe('buildGraphLinks', () => {
  it('keeps the backend source -> target direction', () => {
    const links = buildGraphLinks([{ sourceNoteId: '1', targetNoteId: '2' }])

    expect(links).toEqual([
      {
        source: '1',
        target: '2',
        lineStyle: { curveness: UNIDIRECTIONAL_CURVENESS },
      },
    ])
  })

  it('separates both directions of a bidirectional pair with a larger curvature', () => {
    const links = buildGraphLinks([
      { sourceNoteId: '1', targetNoteId: '2' },
      { sourceNoteId: '2', targetNoteId: '1' },
      { sourceNoteId: '2', targetNoteId: '3' },
    ])

    expect(links.map((link) => [link.source, link.target])).toEqual([
      ['1', '2'],
      ['2', '1'],
      ['2', '3'],
    ])
    expect(links[0]?.lineStyle.curveness).toBe(BIDIRECTIONAL_CURVENESS)
    expect(links[1]?.lineStyle.curveness).toBe(BIDIRECTIONAL_CURVENESS)
    expect(links[0]?.lineStyle.curveness).toBeGreaterThan(UNIDIRECTIONAL_CURVENESS)
    expect(links[2]?.lineStyle.curveness).toBe(UNIDIRECTIONAL_CURVENESS)
  })

  it('does not treat a missing reverse edge as bidirectional', () => {
    const links = buildGraphLinks([
      { sourceNoteId: '1', targetNoteId: '2' },
      { sourceNoteId: '3', targetNoteId: '2' },
    ])

    expect(links.every((link) => link.lineStyle.curveness === UNIDIRECTIONAL_CURVENESS)).toBe(true)
  })
})

describe('graph tooltip', () => {
  const data = { nodes: [{ noteId: '1', title: '极限', folderId: null }] }

  it('states the reference direction for edges', () => {
    const html = formatGraphTooltip(
      { dataType: 'edge', data: { source: '1', target: '2' } },
      { nodes: [...data.nodes, { noteId: '2', title: '积分', folderId: null }] },
    )

    expect(html).toContain('引用了')
  })

  it('escapes user-controlled titles', () => {
    const html = formatGraphTooltip(
      { dataType: 'edge', data: { source: '1', target: '2' } },
      {
        nodes: [
          { noteId: '1', title: '<img src=x onerror=alert(1)>', folderId: null },
          { noteId: '2', title: 'a & "b"', folderId: null },
        ],
      },
    )

    expect(html).not.toContain('<img')
    expect(html).toContain('&lt;img src=x onerror=alert(1)&gt;')
    expect(html).toContain('a &amp; &quot;b&quot;')
  })

  it('escapes node titles', () => {
    const html = formatGraphTooltip(
      { dataType: 'node', data: { name: '<script>alert(1)</script>' } },
      data,
    )

    expect(html).not.toContain('<script>')
    expect(html).toContain('&lt;script&gt;')
  })

  it('escapes every special character', () => {
    expect(escapeHtml(`&<>"'`)).toBe('&amp;&lt;&gt;&quot;&#39;')
  })
})
