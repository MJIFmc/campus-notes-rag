import { reactive } from 'vue'

/**
 * 页面与外壳（AppLayout）之间共享的轻量状态。
 * 面包屑由页面填充，编辑器脏标记由笔记页同步，状态栏与面包屑在 AppLayout 中读取。
 */
export const workspace = reactive({
  trail: [] as string[],
  dirty: false,
  /**
   * 编辑区是否停在顶端：当前模式下所有滚动容器的 `scrollTop` 都为 0。
   * NoteEditor 写入，AppLayout 在窄屏笔记页据此淡入淡出状态栏。
   * 没有选中笔记或编辑器尚未挂载时按「在顶端」处理。
   */
  editorAtTop: true,
})
