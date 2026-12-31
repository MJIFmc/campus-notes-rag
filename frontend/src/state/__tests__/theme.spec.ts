import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { THEME_STORAGE_KEY, initTheme, isDark, setTheme, theme, toggleTheme } from '@/state/theme'

/** jsdom 不跑媒体查询，每个用例自己声明系统偏好并手动触发变化。 */
function stubSystemPrefersDark(matches: boolean) {
  const listeners = new Set<(event: MediaQueryListEvent) => void>()
  const query = {
    matches,
    media: '(prefers-color-scheme: dark)',
    addEventListener: (_type: string, listener: (event: MediaQueryListEvent) => void) => {
      listeners.add(listener)
    },
    removeEventListener: (_type: string, listener: (event: MediaQueryListEvent) => void) => {
      listeners.delete(listener)
    },
  }
  window.matchMedia = vi.fn(() => query) as unknown as typeof window.matchMedia
  return {
    listeners,
    change(next: boolean) {
      query.matches = next
      listeners.forEach((listener) => listener({ matches: next } as MediaQueryListEvent))
    },
  }
}

describe('theme state', () => {
  beforeEach(() => {
    localStorage.clear()
    document.documentElement.classList.remove('dark')
  })

  afterEach(() => {
    vi.restoreAllMocks()
    Reflect.deleteProperty(window, 'matchMedia')
  })

  it('follows the system preference on a first visit without persisting anything', () => {
    stubSystemPrefersDark(true)

    initTheme()

    expect(document.documentElement.classList.contains('dark')).toBe(true)
    expect(isDark.value).toBe(true)
    expect(theme.value).toBe('dark')
    expect(localStorage.getItem(THEME_STORAGE_KEY)).toBeNull()
  })

  it('falls back to light when the browser exposes no matchMedia', () => {
    Reflect.deleteProperty(window, 'matchMedia')

    initTheme()

    expect(isDark.value).toBe(false)
    expect(document.documentElement.classList.contains('dark')).toBe(false)
  })

  it('keeps following the system until the user picks a theme', () => {
    const system = stubSystemPrefersDark(false)
    initTheme()
    expect(isDark.value).toBe(false)

    system.change(true)
    expect(isDark.value).toBe(true)

    setTheme('light')
    expect(localStorage.getItem(THEME_STORAGE_KEY)).toBe('light')
    expect(isDark.value).toBe(false)
    expect(system.listeners.size).toBe(0)

    // 用户已选择：系统再变也不跟随。
    system.change(true)
    expect(isDark.value).toBe(false)
  })

  it('toggles between the two modes and persists the choice', () => {
    stubSystemPrefersDark(false)
    initTheme()

    toggleTheme()
    expect(isDark.value).toBe(true)
    expect(document.documentElement.classList.contains('dark')).toBe(true)
    expect(localStorage.getItem(THEME_STORAGE_KEY)).toBe('dark')

    toggleTheme()
    expect(isDark.value).toBe(false)
    expect(document.documentElement.classList.contains('dark')).toBe(false)
    expect(localStorage.getItem(THEME_STORAGE_KEY)).toBe('light')
  })

  it('prefers the persisted choice over the system preference', () => {
    localStorage.setItem(THEME_STORAGE_KEY, 'light')
    const system = stubSystemPrefersDark(true)

    initTheme()

    expect(isDark.value).toBe(false)
    expect(document.documentElement.classList.contains('dark')).toBe(false)
    expect(system.listeners.size).toBe(0)
  })

  it('still switches when localStorage cannot be written', () => {
    stubSystemPrefersDark(false)
    initTheme()
    vi.spyOn(Storage.prototype, 'setItem').mockImplementation(() => {
      throw new Error('quota exceeded')
    })

    toggleTheme()

    expect(isDark.value).toBe(true)
    expect(document.documentElement.classList.contains('dark')).toBe(true)
  })
})
