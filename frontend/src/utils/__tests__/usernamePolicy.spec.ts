import { describe, expect, it } from 'vitest'
import { usernamePolicyError } from '@/utils/usernamePolicy'

describe('usernamePolicyError', () => {
  it('accepts letters, digits and underscore', () => {
    expect(usernamePolicyError('alice_01')).toBeNull()
    expect(usernamePolicyError('202412390316')).toBeNull()
    expect(usernamePolicyError('Alice_01')).toBeNull()
    expect(usernamePolicyError('  alice_01  ')).toBeNull()
  })

  it('rejects invalid length or characters', () => {
    expect(usernamePolicyError('ab')).not.toBeNull()
    expect(usernamePolicyError('a'.repeat(51))).not.toBeNull()
    expect(usernamePolicyError('bad name')).not.toBeNull()
    expect(usernamePolicyError('bad-name')).not.toBeNull()
    expect(usernamePolicyError('名字abc')).not.toBeNull()
  })

  it('rejects reserved usernames case-insensitively', () => {
    for (const name of [
      'admin',
      'Admin',
      'ROOT',
      'administrator',
      'system',
      'support',
      'moderator',
      'superadmin',
    ]) {
      expect(usernamePolicyError(name)).not.toBeNull()
    }
  })
})
