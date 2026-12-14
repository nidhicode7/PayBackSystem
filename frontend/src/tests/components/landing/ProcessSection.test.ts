import { mount } from '@vue/test-utils'
import ProcessSection from '@/components/landing/ProcessSection.vue'

describe('ProcessSection.vue', () => {
  it('should mount without crashing', () => {
    const wrapper = mount(ProcessSection)
    expect(wrapper.exists()).toBe(true)
  })

  it('should render markup', () => {
    const wrapper = mount(ProcessSection)
    expect(wrapper.html()).toBeTruthy()
  })

  it('should create Vue instance', () => {
    const wrapper = mount(ProcessSection)
    expect(wrapper.vm).toBeDefined()
  })
})
