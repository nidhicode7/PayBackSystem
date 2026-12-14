import { mount } from '@vue/test-utils'
import HeroSection from '@/components/landing/HeroSection.vue'

describe('HeroSection.vue', () => {
  it('should mount without crashing', () => {
    const wrapper = mount(HeroSection)
    expect(wrapper.exists()).toBe(true)
  })

  it('should render markup', () => {
    const wrapper = mount(HeroSection)
    expect(wrapper.html()).toBeTruthy()
  })

  it('should have a Vue instance', () => {
    const wrapper = mount(HeroSection)
    expect(wrapper.vm).toBeDefined()
  })
})
