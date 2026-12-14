import { mount } from '@vue/test-utils'
import FAQSection from '@/components/landing/FAQSection.vue'

describe('FAQSection.vue', () => {
  it('should mount without crashing', () => {
    const wrapper = mount(FAQSection)
    expect(wrapper.exists()).toBe(true)
  })

  it('should render something', () => {
    const wrapper = mount(FAQSection)
    expect(wrapper.html()).toBeTruthy()
  })

  it('should expose Vue instance', () => {
    const wrapper = mount(FAQSection)
    expect(wrapper.vm).toBeTruthy()
  })
})
