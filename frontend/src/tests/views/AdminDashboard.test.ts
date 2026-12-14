import { mount } from '@vue/test-utils'
import AdminDashboard from '@/views/AdminDashboard.vue'

describe('AdminDashboard.vue', () => {
  it('should mount without crashing', () => {
    const wrapper = mount(AdminDashboard)
    expect(wrapper.exists()).toBe(true)
  })

  it('should contain valid Vue component instance', () => {
    const wrapper = mount(AdminDashboard)
    expect(wrapper.vm.$el).toBeDefined()
  })

  it('should render dashboard content', () => {
    const wrapper = mount(AdminDashboard)
    expect(wrapper.html()).toBeTruthy()
  })
})
