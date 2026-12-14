import { mount } from '@vue/test-utils'
import ProductDemo from '@/components/landing/ProductDemo.vue'

describe('ProductDemo.vue', () => {
  it('should mount without crashing', () => {
    const wrapper = mount(ProductDemo)
    expect(wrapper.exists()).toBe(true)
  })

  it('should render HTML', () => {
    const wrapper = mount(ProductDemo)
    expect(wrapper.html()).toBeTruthy()
  })

  it('should expose Vue instance', () => {
    const wrapper = mount(ProductDemo)
    expect(wrapper.vm).toBeTruthy()
  })
})
