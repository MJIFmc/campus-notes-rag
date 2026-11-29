import { config } from 'md-editor-v3'
import footnote from 'markdown-it-footnote'
import mermaid from 'mermaid'
import { wikiLinksPlugin } from '@/utils/wikiLinks'

config({
  markdownItConfig(md) {
    md.set({ html: true })
    md.use(footnote)
    md.use(wikiLinksPlugin)
  },
  editorExtensions: {
    mermaid: { instance: mermaid },
  },
})
