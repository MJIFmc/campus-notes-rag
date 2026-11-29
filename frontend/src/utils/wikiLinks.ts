import type MarkdownIt from 'markdown-it'

/**
 * Renders `[[target]]`, `[[target|alias]]` and `[[target#heading]]` as
 * anchors carrying the target title in a data attribute. The editor
 * intercepts clicks and resolves the title against the loaded notes.
 */
export function wikiLinksPlugin(md: MarkdownIt): void {
  md.inline.ruler.before('link', 'wiki_link', (state, silent) => {
    const start = state.pos
    const source = state.src
    if (source.charCodeAt(start) !== 0x5b || source.charCodeAt(start + 1) !== 0x5b) {
      return false
    }
    const end = source.indexOf(']]', start + 2)
    if (end < 0) return false

    const inner = source.slice(start + 2, end)
    if (!inner || inner.includes('\n') || inner.includes('[') || inner.includes(']')) {
      return false
    }

    const pipe = inner.indexOf('|')
    const rawTarget = pipe >= 0 ? inner.slice(0, pipe) : inner
    const rawLabel = pipe >= 0 ? inner.slice(pipe + 1) : inner
    const withoutAnchor = (value: string) => {
      const hash = value.indexOf('#')
      return hash >= 0 ? value.slice(0, hash) : value
    }
    const targetPart = withoutAnchor(rawTarget).trim()
    const labelPart = withoutAnchor(rawLabel).trim()
    if (!targetPart || !labelPart) return false

    if (!silent) {
      const token = state.push('wiki_link', 'a', 0)
      token.content = labelPart
      token.attrs = [
        ['href', '#'],
        ['class', 'wiki-link'],
        ['data-wiki-title', targetPart],
      ]
    }
    state.pos = end + 2
    return true
  })

  md.renderer.rules.wiki_link = (tokens, idx) => {
    const token = tokens[idx]
    if (!token) return ''
    const target = md.utils.escapeHtml(token.attrGet('data-wiki-title') ?? '')
    return `<a href="#" class="wiki-link" data-wiki-title="${target}">${md.utils.escapeHtml(token.content)}</a>`
  }
}
