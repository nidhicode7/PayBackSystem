import { mount } from '@vue/test-utils'
import DotBackground from '@/components/DotBackground.vue'

describe('DotBackground.vue', () => {
  it('should mount without crashing', () => {
    const wrapper = mount(DotBackground)
    expect(wrapper.exists()).toBe(true)
  })

  it('renders dot layer and purple glow', () => {
    const wrapper = mount(DotBackground)
    expect(wrapper.html()).toContain('dot-layer')
    expect(wrapper.html()).toContain('purple-glow')
  })
})
