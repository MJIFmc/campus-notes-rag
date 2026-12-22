import { flushPromises, mount } from '@vue/test-utils'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import ElementPlus from 'element-plus'
import { createPinia, setActivePinia } from 'pinia'
import AppLayout from '@/components/AppLayout.vue'
import { useAuthStore } from '@/stores/auth'

const push = vi.hoisted(() => vi.fn())

vi.mock('vue-router', () => ({
  useRouter: () => ({ push }),
  useRoute: () => ({ name: 'graph' }),
}))

const RouterLinkStub = {
  name: 'RouterLink',
  props: ['to'],
  template: '<a><slot /></a>',
}

function mountLayout(pinia: ReturnType<typeof createPinia>) {
  return mount(AppLayout, {
    global: {
      plugins: [pinia, ElementPlus],
      stubs: { RouterLink: RouterLinkStub },
    },
  })
}

describe('AppLayout', () => {
  let pinia: ReturnType<typeof createPinia>

  beforeEach(() => {
    vi.clearAllMocks()
    localStorage.clear()
    pinia = createPinia()
    setActivePinia(pinia)
  })

  it('renders the global navigation and highlights the active route', async () => {
    await useAuthStore(pinia).initialize()
    const wrapper = mountLayout(pinia)
    await flushPromises()

    for (const label of ['笔记', '知识图谱', 'AI 问答', '语义搜索', '资料', '设置', '关于']) {
      expect(wrapper.text()).toContain(label)
    }
    const active = wrapper.findAll('.app-nav-link').find((link) => link.text().includes('知识图谱'))
    expect(active?.classes()).toContain('is-active')
  })

  it('shows the current user and logs out from the header', async () => {
    const auth = useAuthStore(pinia)
    auth.user = { userId: '2', username: 'alice', role: 'STUDENT' }
    const wrapper = mountLayout(pinia)
    await flushPromises()

    expect(wrapper.find('.app-username').text()).toBe('alice')
    expect(wrapper.text()).toContain('STUDENT')

    const logout = wrapper.findAll('button').find((button) => button.text().includes('退出登录'))
    expect(logout).toBeTruthy()
    await logout!.trigger('click')
    await flushPromises()

    expect(auth.user).toBeNull()
    expect(push).toHaveBeenCalledWith({ name: 'login' })
  })

  it('shows a login entry for anonymous visitors', async () => {
    await useAuthStore(pinia).initialize()
    const wrapper = mountLayout(pinia)
    await flushPromises()

    expect(wrapper.text()).toContain('登录')
    expect(wrapper.findAll('button').some((button) => button.text().includes('退出登录'))).toBe(
      false,
    )
  })
})
