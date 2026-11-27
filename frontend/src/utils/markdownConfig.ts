import { config } from 'md-editor-v3'
import footnote from 'markdown-it-footnote'
import mermaid from 'mermaid'

config({
  markdownItConfig(md) {
    md.set({ html: true })
    md.use(footnote)
  },
  editorExtensions: {
    mermaid: { instance: mermaid },
  },
})
