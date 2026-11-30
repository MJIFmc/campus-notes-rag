import DOMPurify from 'dompurify'

/**
 * Sanitizes HTML produced by the Markdown preview. DOMPurify removes scripts,
 * event handlers and other unsafe markup before it reaches the DOM.
 */
export function sanitizeHtml(html: string): string {
  return DOMPurify.sanitize(html)
}

/**
 * Stricter policy for AI-generated answers: normal Markdown output (headings,
 * emphasis, lists, links, code) is kept, but embedded styles, frames and
 * images are dropped so model output cannot restyle or exfiltrate through the
 * page.
 */
export function sanitizeAiHtml(html: string): string {
  return DOMPurify.sanitize(html, {
    FORBID_TAGS: ['style', 'iframe', 'img'],
    FORBID_ATTR: ['style'],
  })
}
