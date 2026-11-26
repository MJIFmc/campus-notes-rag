import { beforeEach, describe, expect, it, vi } from 'vitest'
import { authGuard } from '@/router'

const auth = vi.hoisted(() => ({
  initialize: vi.fn(),
  isAuthenticated: false,
}))

vi.mock('@/stores/auth', () => ({
  useAuthStore: () => auth,
}))

describe('authGuard', () => {
  beforeEach(() => {
    auth.initialize.mockReset()
    auth.isAuthenticated = false
  })

  it('redirects unauthenticated user from protected route', async () => {
    auth.initialize.mockResolvedValue(undefined)
    const result = await authGuard({ name: 'home', fullPath: '/', meta: { requiresAuth: true } } as never)
    expect(result).toEqual({ name: 'login', query: { redirect: '/' } })
  })

  it('allows authenticated user into protected route', async () => {
    auth.isAuthenticated = true
    auth.initialize.mockResolvedValue(undefined)
    const result = await authGuard({ name: 'home', fullPath: '/', meta: { requiresAuth: true } } as never)
    expect(result).toBe(true)
  })

  it('redirects authenticated user away from login', async () => {
    auth.isAuthenticated = true
    auth.initialize.mockResolvedValue(undefined)
    const result = await authGuard({ name: 'login', fullPath: '/login', meta: {} } as never)
    expect(result).toEqual({ name: 'home' })
  })
})
