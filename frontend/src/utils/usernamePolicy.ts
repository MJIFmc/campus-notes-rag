export const USERNAME_PATTERN = /^[A-Za-z0-9_]{3,50}$/

export const RESERVED_USERNAMES = new Set([
  'admin',
  'administrator',
  'root',
  'system',
  'support',
  'moderator',
  'superadmin',
])

export function usernamePolicyError(username: string | null | undefined): string | null {
  const value = (username ?? '').trim()
  if (value.length < 3 || value.length > 50) return '用户名长度需为 3-50 个字符'
  if (!USERNAME_PATTERN.test(value)) return '用户名只能包含字母、数字、下划线'
  if (RESERVED_USERNAMES.has(value.toLowerCase())) return '该用户名不可用'
  return null
}
