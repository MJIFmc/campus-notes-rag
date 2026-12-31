import { computed, readonly, ref } from 'vue'

/**
 * 主题状态：二态（浅 / 深），全站共用。
 *
 * - 首次访问（没有持久化记录）跟随 `prefers-color-scheme`，并监听系统变化；
 * - 用户一旦选择（命令面板或顶栏按钮）就写入 `localStorage['campus_notes_theme']`，
 *   并停止跟随系统，之后以用户选择为准；
 * - `dark` class 由 `initTheme()` 在 app 挂载前同步加到 `<html>` 上，避免首帧闪白。
 *   深色只通过 `html.dark` 覆盖 token 实现（见 `styles/tokens.css`）。
 */
export type ThemeMode = 'light' | 'dark'

export const THEME_STORAGE_KEY = 'campus_notes_theme'

const DARK_QUERY = '(prefers-color-scheme: dark)'

const isDarkRef = ref(false)

/** 当前是否为深色；组件与命令面板读它来渲染图标、决定重画。 */
export const isDark = readonly(isDarkRef)

/** md-editor 的 `theme` prop 取值（库 prop → 根元素 `data-theme` → 库自带 `--md-*`）。 */
export const theme = computed<ThemeMode>(() => (isDarkRef.value ? 'dark' : 'light'))

/** 用户是否已经明确选择过（已持久化）；未选择时跟随系统。 */
let userChose = false
let systemQuery: MediaQueryList | null = null

function readStoredMode(): ThemeMode | null {
  try {
    const value = localStorage.getItem(THEME_STORAGE_KEY)
    return value === 'dark' || value === 'light' ? value : null
  } catch {
    // localStorage 不可用时按「未选择」处理，回到跟随系统
    return null
  }
}

function writeStoredMode(mode: ThemeMode): void {
  try {
    localStorage.setItem(THEME_STORAGE_KEY, mode)
  } catch {
    // localStorage 不可用时只影响记忆，不影响功能
  }
}

function applyMode(mode: ThemeMode): void {
  const dark = mode === 'dark'
  // 先落 class 再改响应式状态：监听主题的组件（如图谱重画）在回调里读到的
  // 计算样式已经是新的。
  if (typeof document !== 'undefined') {
    document.documentElement.classList.toggle('dark', dark)
  }
  isDarkRef.value = dark
}

function handleSystemChange(event: MediaQueryListEvent): void {
  if (userChose) return
  applyMode(event.matches ? 'dark' : 'light')
}

function stopFollowingSystem(): void {
  systemQuery?.removeEventListener('change', handleSystemChange)
  systemQuery = null
}

function matchDarkQuery(): MediaQueryList | null {
  // jsdom 没有 matchMedia；缺失时按浅色处理。
  if (typeof window === 'undefined' || typeof window.matchMedia !== 'function') return null
  return window.matchMedia(DARK_QUERY)
}

/**
 * 在 app 挂载前同步调用：读持久化记录 / 系统偏好，把 `dark` class 落到 `<html>` 上。
 * 可以重复调用，每次都会重新读一次状态并重挂系统监听。
 */
export function initTheme(): void {
  stopFollowingSystem()
  const stored = readStoredMode()
  userChose = stored !== null
  if (stored) {
    applyMode(stored)
    return
  }
  const query = matchDarkQuery()
  applyMode(query?.matches ? 'dark' : 'light')
  if (query) {
    systemQuery = query
    systemQuery.addEventListener('change', handleSystemChange)
  }
}

/** 用户显式选择：持久化并停止跟随系统。 */
export function setTheme(mode: ThemeMode): void {
  userChose = true
  stopFollowingSystem()
  writeStoredMode(mode)
  applyMode(mode)
}

export function toggleTheme(): void {
  setTheme(isDarkRef.value ? 'light' : 'dark')
}
