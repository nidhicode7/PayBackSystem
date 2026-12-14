import { mount } from '@vue/test-utils'
import FeaturesSection from '@/components/landing/FeaturesSection.vue'

describe('FeaturesSection.vue', () => {
  it('should mount without crashing', () => {
    const wrapper = mount(FeaturesSection)
    expect(wrapper.exists()).toBe(true)
  })

  it('should render markup', () => {
    const wrapper = mount(FeaturesSection)
    expect(wrapper.html()).toBeTruthy()
  })

  it('should have a Vue instance', () => {
    const wrapper = mount(FeaturesSection)
    expect(wrapper.vm).toBeDefined()
  })
})
