import { mount } from '@vue/test-utils'
import Navbar from '@/components/landing/Navbar.vue'

describe('Navbar.vue', () => {
  it('should mount without crashing', () => {
    const wrapper = mount(Navbar)
    expect(wrapper.exists()).toBe(true)
  })

  it('should render HTML output', () => {
    const wrapper = mount(Navbar)
    expect(wrapper.html()).toBeTruthy()
  })

  it('should expose Vue instance', () => {
    const wrapper = mount(Navbar)
    expect(wrapper.vm).toBeTruthy()
  })
})
