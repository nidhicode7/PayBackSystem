import { mount } from '@vue/test-utils'
import StatsSection from '@/components/landing/StatsSection.vue'

describe('StatsSection.vue', () => {
  it('should mount without crashing', () => {
    const wrapper = mount(StatsSection)
    expect(wrapper.exists()).toBe(true)
  })

  it('should render markup', () => {
    const wrapper = mount(StatsSection)
    expect(wrapper.html()).toBeTruthy()
  })

  it('should have Vue instance', () => {
    const wrapper = mount(StatsSection)
    expect(wrapper.vm).toBeDefined()
  })
})
