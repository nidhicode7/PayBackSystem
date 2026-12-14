/**
 * @author Nidhishaa
 */
import { mount } from '@vue/test-utils'
import LoginPage from '@/views/LoginPage.vue'

describe('LoginPage.vue', () => {
  it('should mount without crashing', () => {
    const wrapper = mount(LoginPage)
    expect(wrapper.exists()).toBe(true)
  })

  it('renders Login button', () => {
    const wrapper = mount(LoginPage)
    expect(wrapper.text()).toMatch(/Login|Send OTP/) // Covers both employee and admin login
  })

  it('renders Create Account button', () => {
    const wrapper = mount(LoginPage)
    expect(wrapper.text()).toContain('Create Account')
  })

  it('should have valid component instance', () => {
    const wrapper = mount(LoginPage)
    expect(wrapper.vm).toBeDefined()
  })
})
