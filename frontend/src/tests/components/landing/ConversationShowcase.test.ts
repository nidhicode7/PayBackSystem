import { mount } from '@vue/test-utils'
import ConversationShowcase from '@/components/landing/ConversationShowcase.vue'

describe('ConversationShowcase.vue', () => {
  it('should mount without crashing', () => {
    const wrapper = mount(ConversationShowcase)
    expect(wrapper.exists()).toBe(true)
  })

  it('should render markup', () => {
    const wrapper = mount(ConversationShowcase)
    expect(wrapper.html()).toBeTruthy()
  })

  it('should have component instance', () => {
    const wrapper = mount(ConversationShowcase)
    expect(wrapper.vm).toBeTruthy()
  })
})
