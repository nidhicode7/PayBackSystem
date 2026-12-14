import { mount } from '@vue/test-utils'
import AdminLayout from '@/components/admin/layout/AdminLayout.vue'

describe('AdminLayout.vue', () => {
  it('should mount without crashing', () => {
    const wrapper = mount(AdminLayout)
    expect(wrapper.exists()).toBe(true)
  })

  it('should render HTML content', () => {
    const wrapper = mount(AdminLayout)
    expect(wrapper.html()).toBeTruthy()
  })

  it('should expose Vue instance', () => {
    const wrapper = mount(AdminLayout)
    expect(wrapper.vm).toBeDefined()
  })
})
