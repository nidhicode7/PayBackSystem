import { mount } from '@vue/test-utils'
import CTABanner from '@/components/landing/CTABanner.vue'

describe('CTABanner.vue', () => {
  it('should mount without crashing', () => {
    const wrapper = mount(CTABanner)
    expect(wrapper.exists()).toBe(true)
  })

  it('should render HTML output', () => {
    const wrapper = mount(CTABanner)
    expect(wrapper.html()).toBeTruthy()
  })

  it('should create component instance', () => {
    const wrapper = mount(CTABanner)
    expect(wrapper.vm).toBeDefined()
  })
})
