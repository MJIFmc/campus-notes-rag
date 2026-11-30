import { describe, expect, it } from 'vitest'
import { sanitizeAiHtml, sanitizeHtml } from '@/utils/markdown'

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

describe('sanitizeAiHtml', () => {
  it('strips style, iframe and img while keeping normal markdown markup', () => {
    const result = sanitizeAiHtml(
      '<style>body{display:none}</style>' +
        '<iframe src="https://example.com"></iframe>' +
        '<img src="https://example.com/tracker.png">' +
        '<p style="color:red">正文</p>' +
        '<strong>重点</strong>' +
        '<a href="https://example.com">链接</a>',
    )

    expect(result).not.toContain('<style')
    expect(result).not.toContain('display:none')
    expect(result).not.toContain('<iframe')
    expect(result).not.toContain('<img')
    expect(result).not.toContain('style=')
    expect(result).toContain('<strong>重点</strong>')
    expect(result).toContain('<a href="https://example.com">链接</a>')
  })

  it('still keeps the default script and event-handler protections', () => {
    const result = sanitizeAiHtml('<script>alert(1)</script><p onclick="x">ok</p>')

    expect(result).not.toContain('<script')
    expect(result).not.toContain('onclick')
    expect(result).toContain('<p>ok</p>')
  })
})
