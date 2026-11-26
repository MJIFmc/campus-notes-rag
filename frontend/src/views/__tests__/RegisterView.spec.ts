import { mount, flushPromises } from '@vue/test-utils'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import ElementPlus from 'element-plus'
import RegisterView from '@/views/RegisterView.vue'

const register = vi.fn()
const push = vi.fn()
vi.mock('@/stores/auth', () => ({ useAuthStore: () => ({ register }) }))
vi.mock('vue-router', () => ({ useRouter: () => ({ push }) }))

describe('RegisterView', () => {
  beforeEach(() => {
    vi.clearAllMocks()
  })

  it('does not register when passwords differ', async () => {
    const wrapper = mount(RegisterView, {
      global: { plugins: [ElementPlus], stubs: { RouterLink: true } },
    })
    const inputs = wrapper.findAll('input')
    await inputs[0]!.setValue('alice')
    await inputs[1]!.setValue('12345678')
    await inputs[2]!.setValue('87654321')
    await wrapper.find('form').trigger('submit')
    await flushPromises()
    expect(register).not.toHaveBeenCalled()
  })

  it('registers and navigates to login', async () => {
    register.mockResolvedValue(undefined)
    const wrapper = mount(RegisterView, {
      global: { plugins: [ElementPlus], stubs: { RouterLink: true } },
    })
    const inputs = wrapper.findAll('input')
    await inputs[0]!.setValue('alice')
    await inputs[1]!.setValue('12345678')
    await inputs[2]!.setValue('12345678')
    await wrapper.find('form').trigger('submit')
    await flushPromises()
    expect(register).toHaveBeenCalledWith('alice', '12345678')
    expect(push).toHaveBeenCalledWith({ name: 'login' })
  })

  it('does not register reserved usernames', async () => {
    const wrapper = mount(RegisterView, {
      global: { plugins: [ElementPlus], stubs: { RouterLink: true } },
    })
    const inputs = wrapper.findAll('input')
    await inputs[0]!.setValue('admin')
    await inputs[1]!.setValue('12345678')
    await inputs[2]!.setValue('12345678')
    await wrapper.find('form').trigger('submit')
    await flushPromises()
    expect(register).not.toHaveBeenCalled()
  })

  it('does not register invalid username characters', async () => {
    const wrapper = mount(RegisterView, {
      global: { plugins: [ElementPlus], stubs: { RouterLink: true } },
    })
    const inputs = wrapper.findAll('input')
    await inputs[0]!.setValue('bad name')
    await inputs[1]!.setValue('12345678')
    await inputs[2]!.setValue('12345678')
    await wrapper.find('form').trigger('submit')
    await flushPromises()
    expect(register).not.toHaveBeenCalled()
  })
})
