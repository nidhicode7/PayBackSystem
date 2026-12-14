import { mount } from '@vue/test-utils'
import Footer from '@/components/landing/Footer.vue'

describe('Footer.vue', () => {
  it('should mount without crashing', () => {
    const wrapper = mount(Footer)
    expect(wrapper.exists()).toBe(true)
  })

  it('should render HTML', () => {
    const wrapper = mount(Footer)
    expect(wrapper.html()).toBeTruthy()
  })

  it('should expose component instance', () => {
    const wrapper = mount(Footer)
    expect(wrapper.vm).toBeTruthy()
  })
})
