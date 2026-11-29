import DOMPurify from 'dompurify'

/**
 * Sanitizes HTML produced by the Markdown preview. DOMPurify removes scripts,
 * event handlers and other unsafe markup before it reaches the DOM.
 */
export function sanitizeHtml(html: string): string {
  return DOMPurify.sanitize(html)
}
