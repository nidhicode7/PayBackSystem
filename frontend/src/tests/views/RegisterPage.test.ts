/**
 * @author Nidhishaa
 */
import { mount } from '@vue/test-utils'
import RegisterPage from '@/views/RegisterPage.vue'

describe('RegisterPage.vue', () => {
  it('should mount without crashing', () => {
    const wrapper = mount(RegisterPage)
    expect(wrapper.exists()).toBe(true)
  })

  it('renders Register button', () => {
    const wrapper = mount(RegisterPage)
    expect(wrapper.text()).toContain('Register')
  })

  it('renders login prompt', () => {
    const wrapper = mount(RegisterPage)
    expect(wrapper.text()).toContain('Already have an account?')
  })

  it('should have a valid component instance', () => {
    const wrapper = mount(RegisterPage)
    expect(wrapper.vm).toBeDefined()
  })
})
