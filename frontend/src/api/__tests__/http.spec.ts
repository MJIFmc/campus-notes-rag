import { describe, expect, it } from 'vitest'
import { isAuthEndpoint } from '@/api/http'

describe('isAuthEndpoint', () => {
  it('returns true for login and register', () => {
    expect(isAuthEndpoint('/auth/login')).toBe(true)
    expect(isAuthEndpoint('/auth/register')).toBe(true)
  })

  it('returns false for other endpoints', () => {
    expect(isAuthEndpoint('/notes')).toBe(false)
    expect(isAuthEndpoint(undefined)).toBe(false)
  })
})
