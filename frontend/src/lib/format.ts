const dateFormat = new Intl.DateTimeFormat('en-IN', { day: 'numeric', month: 'short', year: 'numeric' })

/** "12 Dec 2026". Accepts ISO dates ("2026-12-12") and timestamps. */
export function formatDate(value: string | null | undefined): string {
  if (!value) return ''
  const date = /^\d{4}-\d{2}-\d{2}$/.test(value) ? new Date(`${value}T00:00:00`) : new Date(value)
  return Number.isNaN(date.getTime()) ? '' : dateFormat.format(date)
}

/** "today", "3 days ago", "2 months ago". */
export function timeAgo(value: string | null | undefined, now = Date.now()): string {
  if (!value) return ''
  const days = Math.floor((now - new Date(value).getTime()) / 86_400_000)
  if (days <= 0) return 'today'
  if (days === 1) return 'yesterday'
  if (days < 30) return `${days} days ago`
  const months = Math.floor(days / 30)
  return months === 1 ? '1 month ago' : months < 12 ? `${months} months ago` : formatDate(value)
}

/** True once the last day to apply (a calendar date) is over, in the user's own time. */
export function deadlinePassed(deadline: string | null | undefined, now = new Date()): boolean {
  return !!deadline && new Date(`${deadline}T23:59:59.999`) < now
}

/**
 * AI drafts come back as Markdown, but job posts, résumés and cover letters are shown as plain text.
 * Turns headings into plain lines, drops bold/italic markers and makes list items "• " bullets.
 */
export function markdownToPlain(text: string): string {
  return text
    .replace(/^#{1,6}\s+/gm, '')
    .replace(/\*\*(.+?)\*\*/g, '$1')
    .replace(/__(.+?)__/g, '$1')
    .replace(/(^|[^*])\*(?!\s)([^*\n]+?)\*(?!\*)/g, '$1$2')
    .replace(/^[ \t]*[-*+][ \t]+/gm, '• ')
    .replace(/\n{3,}/g, '\n\n')
    .trim()
}

/** Compact amount: ₹12L for INR (lakhs), otherwise $120K. */
function amount(value: number, currency: string): string {
  if (currency === 'INR') {
    if (value >= 10_000_000) return `₹${+(value / 10_000_000).toFixed(1)}Cr`
    if (value >= 100_000) return `₹${+(value / 100_000).toFixed(1)}L`
    return `₹${value.toLocaleString('en-IN')}`
  }
  return new Intl.NumberFormat('en', { style: 'currency', currency, notation: 'compact', maximumFractionDigits: 1 })
    .format(value)
}

/** "₹8L – ₹14L a year", "Up to ₹10L a year", or "" when no salary is given. */
export function formatSalary(min: number | null, max: number | null, currency = 'INR'): string {
  if (min == null && max == null) return ''
  if (min != null && max != null) return `${amount(min, currency)} – ${amount(max, currency)} a year`
  return min != null ? `From ${amount(min, currency)} a year` : `Up to ${amount(max!, currency)} a year`
}

/** One yearly amount, e.g. an expected salary: "₹12L a year". */
export function formatYearly(value: number, currency = 'INR'): string {
  return `${amount(value, currency)} a year`
}

/** "Pune, India" from the parts that are present. */
export function formatPlace(...parts: (string | null | undefined)[]): string {
  return parts.filter(Boolean).join(', ')
}
