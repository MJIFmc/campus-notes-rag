import { describe, expect, it } from 'vitest'
import MarkdownIt from 'markdown-it'
import { wikiLinksPlugin } from '@/utils/wikiLinks'

function render(source: string): string {
  return new MarkdownIt().use(wikiLinksPlugin).render(source)
}

describe('wikiLinksPlugin', () => {
  it('renders a wiki link with the target title as a data attribute', () => {
    const html = render('[[Java OOP 01 基础篇]]')

    expect(html).toContain('class="wiki-link"')
    expect(html).toContain('data-wiki-title="Java OOP 01 基础篇"')
    expect(html).toContain('>Java OOP 01 基础篇</a>')
  })

  it('supports aliases and heading anchors', () => {
    expect(render('[[目标|别名]]')).toContain('data-wiki-title="目标"')
    expect(render('[[目标|别名]]')).toContain('>别名</a>')
    expect(render('[[目标#小节]]')).toContain('data-wiki-title="目标"')
    expect(render('[[目标#小节]]')).toContain('>目标</a>')
  })

  it('does not transform code spans or fenced code', () => {
    const html = render('`[[行内]]`\n\n```\n[[围栏]]\n```\n\n[[正文]]')

    expect(html).not.toContain('data-wiki-title="行内"')
    expect(html).not.toContain('data-wiki-title="围栏"')
    expect(html).toContain('data-wiki-title="正文"')
  })

  it('leaves malformed links as text', () => {
    const html = render('[[]] [[  ]] [[未闭合')
    expect(html).not.toContain('class="wiki-link"')
  })
})
