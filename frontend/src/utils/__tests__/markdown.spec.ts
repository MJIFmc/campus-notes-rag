import { describe, expect, it } from 'vitest'
import { sanitizeHtml } from '@/utils/markdown'

describe('sanitizeHtml', () => {
  it('strips scripts and event handlers while keeping safe markup', () => {
    const result = sanitizeHtml('<script>alert(1)</script><p onclick="x">ok</p>')

    expect(result).not.toContain('<script')
    expect(result).not.toContain('alert(1)')
    expect(result).not.toContain('onclick')
    expect(result).toContain('<p>ok</p>')
  })

  it('keeps markdown-rendered markup but removes inline event handlers', () => {
    const result = sanitizeHtml(
      '<h1>标题</h1><a href="https://example.com">链接</a><img src="x" onerror="alert(1)">',
    )

    expect(result).toContain('<h1>标题</h1>')
    expect(result).toContain('href="https://example.com"')
    expect(result).not.toContain('onerror')
  })

  it('removes javascript: links', () => {
    const result = sanitizeHtml('<a href="javascript:alert(1)">点击</a>')

    expect(result).not.toContain('javascript:')
  })

  it('keeps safe inline HTML while stripping dangerous markup', () => {
    const result = sanitizeHtml(
      '<p><mark>重点</mark></p><details><summary>更多</summary>内容</details><script>alert(1)</script>',
    )

    expect(result).toContain('<mark>重点</mark>')
    expect(result).toContain('<details>')
    expect(result).toContain('<summary>更多</summary>')
    expect(result).not.toContain('<script')
  })
})
