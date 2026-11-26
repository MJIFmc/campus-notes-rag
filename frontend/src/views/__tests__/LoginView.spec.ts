import { mount, flushPromises } from '@vue/test-utils'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import ElementPlus from 'element-plus'
import LoginView from '@/views/LoginView.vue'

const login = vi.fn()
vi.mock('@/stores/auth', () => ({
  useAuthStore: () => ({ login }),
}))
vi.mock('vue-router', () => ({
  useRouter: () => ({ push: vi.fn() }),
  useRoute: () => ({ query: {} }),
}))

describe('LoginView', () => {
  beforeEach(() => {
    vi.clearAllMocks()
  })

  it('submits username and password', async () => {
    login.mockResolvedValue(undefined)
    const wrapper = mount(LoginView, {
      global: { plugins: [ElementPlus], stubs: { RouterLink: true } },
    })
    const inputs = wrapper.findAll('input')
    await inputs[0]!.setValue('alice')
    await inputs[1]!.setValue('12345678')
    await wrapper.find('form').trigger('submit')
    await flushPromises()

    expect(login).toHaveBeenCalledWith('alice', '12345678')
  })
})
