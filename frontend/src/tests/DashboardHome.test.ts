import { mount } from '@vue/test-utils'
import DashboardHome from '@/components/DashboardHome.vue'

describe('DashboardHome.vue', () => {
  it('mounts successfully', () => {
    const wrapper = mount(DashboardHome)
    expect(wrapper.exists()).toBe(true)
  })

  it('creates a Vue instance', () => {
    const wrapper = mount(DashboardHome)
    expect(wrapper.vm).toBeTruthy()
  })

  it('renders some greeting text', () => {
    const wrapper = mount(DashboardHome)
    expect(wrapper.text().toLowerCase()).toContain('good')
  })
})
