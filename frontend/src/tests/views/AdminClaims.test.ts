import { mount } from '@vue/test-utils'
import AdminClaims from '@/views/AdminClaims.vue'

describe('AdminClaims.vue', () => {
  it('should mount without crashing', () => {
    const wrapper = mount(AdminClaims)
    expect(wrapper.exists()).toBe(true)
  })

  it('should initialize component data properly', () => {
    const wrapper = mount(AdminClaims)
    expect(wrapper.vm).toBeDefined()
  })

  it('should render the view without errors', () => {
    const wrapper = mount(AdminClaims)
    expect(wrapper.html().length).toBeGreaterThan(0)
  })
})
