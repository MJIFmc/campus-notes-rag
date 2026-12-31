/*
 * 首帧之前把主题 class 落到 <html> 上。
 *
 * `src/main.ts` 是 deferred module，浏览器可能在它执行之前就画出第一帧（此时 body 还是
 * 浅色画布），所以这里用一条同步的普通脚本先落 class，避免闪白。真正的状态、系统监听与
 * 持久化仍然由 `src/state/theme.ts` 接管（它在挂载前会再读一次同样的键与媒体查询）。
 *
 * 保持与 `state/theme.ts` 一致：键 `campus_notes_theme`，二态 light / dark，
 * 未持久化时跟随 `prefers-color-scheme`。
 */
;(function () {
  try {
    var stored = localStorage.getItem('campus_notes_theme')
    var dark =
      stored === 'dark' ||
      (stored !== 'light' &&
        typeof window.matchMedia === 'function' &&
        window.matchMedia('(prefers-color-scheme: dark)').matches)
    document.documentElement.classList.toggle('dark', dark)
  } catch (error) {
    // localStorage / matchMedia 不可用时保持浅色，main.ts 里的 initTheme() 会兜底
  }
})()
